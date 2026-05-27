package org.example.huesfederation.otp;

import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.TypedQuery;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.Authenticator;
import org.keycloak.connections.jpa.JpaConnectionProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.sessions.AuthenticationSessionModel;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public class PhoneOtpAuthenticator implements Authenticator {

    private static final Logger LOG = Logger.getLogger(PhoneOtpAuthenticator.class);

    private static final String TPL_PHONE_LOGIN = "phone-login.ftl";
    private static final String TPL_OTP_LOGIN = "otp-login.ftl";

    private static final String NOTE_CODE_HASH = "PHONE_OTP_CODE_HASH";
    private static final String NOTE_CREATED_AT = "PHONE_OTP_CREATED_AT";
    private static final String NOTE_ATTEMPTS = "PHONE_OTP_ATTEMPTS";
    private static final String NOTE_TOTAL_ATTEMPTS = "PHONE_OTP_TOTAL_ATTEMPTS";
    private static final String NOTE_USER_ID = "PHONE_OTP_USER_ID";
    private static final String NOTE_RESEND_COUNT = "PHONE_OTP_RESEND_COUNT";

    private static final int OTP_TTL_SECONDS = 60;
    private static final int MAX_ATTEMPTS = 3;
    private static final int MAX_TOTAL_ATTEMPTS = 9;
    private static final int MAX_RESENDS = 3;
    private static final int OTP_DIGITS = 6;
    private static final int OTP_BOUND = 1_000_000;

    private static final Pattern PHONE_PATTERN = Pattern.compile("^0\\d{9,10}$");
    private static final Pattern OTP_PATTERN = Pattern.compile("^\\d{6}$");

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final class Err {
        static final String INVALID_PHONE_FORMAT = "invalidPhoneFormat";
        static final String PHONE_NOT_FOUND = "phoneNotFound";
        static final String OTP_STILL_VALID = "otpStillValid";
        static final String OTP_EXPIRED = "otpExpired";
        static final String OTP_INVALID = "otpInvalid";
        static final String OTP_MAX_ATTEMPTS = "otpMaxAttemptsExceeded";
        static final String OTP_MAX_RESENDS = "otpMaxResendsExceeded";
        static final String LOGIN_REQUIRED = "loginRequired";
        static final String INTERNAL_ERROR = "internalError";
    }

    private static final class Field {
        static final String PHONE = "phone";
        static final String OTP = "otp";
        static final String BACK = "back_to_phone";
        static final String RESEND = "resend_otp";
    }

    private static final class Attr {
        static final String MASKED_PHONE = "maskedPhone";
        static final String OTP_TTL_SECONDS = "otpTtlSeconds";
        static final String OTP_CREATED_EPOCH = "otpCreatedAtEpoch";
    }

    private final SmsService smsService;

    public PhoneOtpAuthenticator(SmsService smsService) {
        this.smsService = smsService;
    }

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        AuthenticationSessionModel session = context.getAuthenticationSession();
        OtpSessionState state = OtpSessionState.from(session);
        String phone = resolvePhoneFromSessionUser(context, session);
        if (state == null || OtpUtils.isBlank(phone)) {
            showPhoneForm(context);
        } else {
            bindUserFromSession(context, session);
            showOtpForm(context, null, phone, false);
        }
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        MultivaluedMap<String, String> form = context.getHttpRequest().getDecodedFormParameters();
        AuthenticationSessionModel session = context.getAuthenticationSession();

        if (isTrue(form, Field.BACK)) {
            clearAuthNotes(session);
            showPhoneForm(context);
            return;
        }

        if (isTrue(form, Field.RESEND)) {
            handleResend(context, session);
            return;
        }

        if (!OtpUtils.isBlank(form.getFirst(Field.PHONE))) {
            handlePhoneSubmission(context, form, session);
            return;
        }

        OtpSessionState state = OtpSessionState.from(session);
        if (state == null) {
            handlePhoneSubmission(context, form, session);
        } else {
            handleOtpSubmission(context, form, session);
        }
    }

    private void handlePhoneSubmission(
            AuthenticationFlowContext context,
            MultivaluedMap<String, String> form,
            AuthenticationSessionModel session) {

        String raw = form.getFirst(Field.PHONE);
        if (OtpUtils.isBlank(raw)) {
            failPhoneForm(context, Err.INVALID_PHONE_FORMAT);
            return;
        }

        String phone = normalizePhone(raw);
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            failPhoneForm(context, Err.INVALID_PHONE_FORMAT);
            return;
        }

        String existingPhone = resolvePhoneFromSessionUser(context, session);
        if (!OtpUtils.isBlank(existingPhone)
                && existingPhone.equals(phone)
                && isOtpStillValid(session)) {
            bindUserFromSession(context, session);
            showOtpForm(context, Err.OTP_STILL_VALID, existingPhone, true);
            return;
        }

        PhoneLookupResult lookup = findActiveUserByPhone(context, phone);
        if (lookup.lookupFailed()) {
            failPhoneForm(context, Err.INTERNAL_ERROR);
            return;
        }

        Optional<UserModel> userOpt = lookup.user();
        if (userOpt.isEmpty()) {
            failPhoneForm(context, Err.PHONE_NOT_FOUND);
            return;
        }

        UserModel user = userOpt.get();
        context.setUser(user);
        sendOtpAndStoreState(context, session, phone, user, 0, 0);
    }

    private void sendOtpAndStoreState(
            AuthenticationFlowContext context,
            AuthenticationSessionModel session,
            String phone,
            UserModel user,
            int resendCount,
            int totalAttempts) {

        String otp = generateOtp();
        String otpHash = OtpUtils.hashOtp(otp);
        long createdAt = Instant.now().getEpochSecond();

        session.setAuthNote(NOTE_CODE_HASH, otpHash);
        session.setAuthNote(NOTE_CREATED_AT, Long.toString(createdAt));
        session.setAuthNote(NOTE_ATTEMPTS, "0");
        session.setAuthNote(NOTE_TOTAL_ATTEMPTS, Integer.toString(totalAttempts));
        session.setAuthNote(NOTE_USER_ID, user.getId());
        session.setAuthNote(NOTE_RESEND_COUNT, Integer.toString(resendCount));

        try {
            smsService.sendOtp(phone, otp);
        } catch (Exception e) {
            LOG.errorf(e, "SMS dispatch failed for phone=%s realm=%s",
                    OtpUtils.maskPhone(phone), context.getRealm().getName());
            clearAuthNotes(session);
            failPhoneForm(context, Err.INTERNAL_ERROR);
            return;
        }

        showOtpForm(context, null, phone, false);
    }

    private void handleResend(AuthenticationFlowContext context, AuthenticationSessionModel session) {
        String phone = resolvePhoneFromSessionUser(context, session);
        if (OtpUtils.isBlank(phone)) {
            failPhoneForm(context, Err.LOGIN_REQUIRED);
            return;
        }

        int resendCount = OtpUtils.parseIntNote(session, NOTE_RESEND_COUNT, 0);
        int totalAttempts = OtpUtils.parseIntNote(session, NOTE_TOTAL_ATTEMPTS, 0);

        if (resendCount >= MAX_RESENDS) {
            clearAuthNotes(session);
            failPhoneForm(context, Err.OTP_MAX_RESENDS);
            return;
        }

        if (totalAttempts >= MAX_TOTAL_ATTEMPTS) {
            clearAuthNotes(session);
            failPhoneForm(context, Err.OTP_MAX_ATTEMPTS);
            return;
        }

        if (isOtpStillValid(session)) {
            showOtpForm(context, Err.OTP_STILL_VALID, phone, true);
            return;
        }

        String userId = session.getAuthNote(NOTE_USER_ID);
        UserModel user = context.getSession().users().getUserById(context.getRealm(), userId);
        if (user == null || !user.isEnabled()) {
            clearAuthNotes(session);
            failPhoneForm(context, Err.PHONE_NOT_FOUND);
            return;
        }

        context.setUser(user);
        sendOtpAndStoreState(context, session, phone, user, resendCount + 1, totalAttempts);
    }

    private void handleOtpSubmission(
            AuthenticationFlowContext context,
            MultivaluedMap<String, String> form,
            AuthenticationSessionModel session) {

        OtpSessionState state = OtpSessionState.from(session);
        if (state == null) {
            LOG.warnf("OTP session state missing or corrupt. realm=%s", context.getRealm().getName());
            clearAuthNotes(session);
            failPhoneForm(context, Err.INTERNAL_ERROR);
            return;
        }

        String phone = resolvePhoneFromSessionUser(context, session);
        if (OtpUtils.isBlank(phone)) {
            clearAuthNotes(session);
            failPhoneForm(context, Err.LOGIN_REQUIRED);
            return;
        }

        if (state.isExpired()) {
            showOtpForm(context, Err.OTP_EXPIRED, phone, true);
            return;
        }

        if (state.attempts >= MAX_ATTEMPTS) {
            resetToPhoneForm(context, session);
            return;
        }

        if (state.totalAttempts >= MAX_TOTAL_ATTEMPTS) {
            resetToPhoneForm(context, session);
            return;
        }

        String entered = form.getFirst(Field.OTP);
        if (OtpUtils.isBlank(entered) || !OTP_PATTERN.matcher(entered.trim()).matches()) {
            recordFailedAttempt(context, session, state, phone);
            return;
        }

        String enteredHash = OtpUtils.hashOtp(entered.trim());
        if (!OtpUtils.constantTimeEquals(state.codeHash, enteredHash)) {
            recordFailedAttempt(context, session, state, phone);
            return;
        }

        completeLogin(context, session, state.userId, phone);
    }

    private void recordFailedAttempt(
            AuthenticationFlowContext context,
            AuthenticationSessionModel session,
            OtpSessionState state,
            String phone) {

        int updatedAttempts = state.attempts + 1;
        int updatedTotalAttempts = state.totalAttempts + 1;

        session.setAuthNote(NOTE_ATTEMPTS, Integer.toString(updatedAttempts));
        session.setAuthNote(NOTE_TOTAL_ATTEMPTS, Integer.toString(updatedTotalAttempts));

        if (updatedAttempts >= MAX_ATTEMPTS || updatedTotalAttempts >= MAX_TOTAL_ATTEMPTS) {
            resetToPhoneForm(context, session);
        } else {
            showOtpForm(context, Err.OTP_INVALID, phone, true);
        }
    }

    private void completeLogin(
            AuthenticationFlowContext context,
            AuthenticationSessionModel session,
            String userId,
            String phone) {

        UserModel user = context.getSession().users().getUserById(context.getRealm(), userId);

        if (user == null || !user.isEnabled()) {
            LOG.warnf("User id=%s no longer active at OTP completion. phone=%s",
                    userId, OtpUtils.maskPhone(phone));
            clearAuthNotes(session);
            failPhoneForm(context, Err.PHONE_NOT_FOUND);
            return;
        }

        context.setUser(user);
        clearAuthNotes(session);
        context.success();
    }

    private void showPhoneForm(AuthenticationFlowContext context) {
        context.challenge(context.form().createForm(TPL_PHONE_LOGIN));
    }

    private void showOtpForm(
            AuthenticationFlowContext context,
            String errorKey,
            String phone,
            boolean failure) {

        long createdAt = OtpUtils.parseCreatedAt(context.getAuthenticationSession());

        var form = context.form()
                .setAttribute(Attr.MASKED_PHONE, OtpUtils.maskPhone(phone))
                .setAttribute(Attr.OTP_TTL_SECONDS, OTP_TTL_SECONDS)
                .setAttribute(Attr.OTP_CREATED_EPOCH, createdAt);

        if (errorKey != null) {
            form.setError(errorKey);
        }

        Response challenge = form.createForm(TPL_OTP_LOGIN);
        if (failure) {
            context.failureChallenge(AuthenticationFlowError.INVALID_CREDENTIALS, challenge);
        } else {
            context.challenge(challenge);
        }
    }

    private void failPhoneForm(AuthenticationFlowContext context, String errorKey) {
        Response challenge = context.form()
                .setError(errorKey)
                .createForm(TPL_PHONE_LOGIN);
        context.failureChallenge(AuthenticationFlowError.INVALID_CREDENTIALS, challenge);
    }

    private void resetToPhoneForm(
            AuthenticationFlowContext context,
            AuthenticationSessionModel session) {

        clearAuthNotes(session);
        failPhoneForm(context, Err.OTP_MAX_ATTEMPTS);
    }

    private PhoneLookupResult findActiveUserByPhone(AuthenticationFlowContext context, String phone) {
        EntityManager em = context.getSession()
                .getProvider(JpaConnectionProvider.class)
                .getEntityManager();
        try {
            TypedQuery<String> q = em.createQuery(
                    "SELECT u.username FROM HuesUserEntity u WHERE u.phone = :phone", String.class);
            q.setParameter("phone", phone);
            q.setMaxResults(2);

            List<String> results = q.getResultList();

            if (results.size() != 1) {
                if (results.size() > 1) {
                    LOG.errorf("Duplicate phone detected in DB, phone=%s realm=%s — refusing login",
                            OtpUtils.maskPhone(phone), context.getRealm().getName());
                }
                return new PhoneLookupResult(Optional.empty(), false);
            }

            String username = results.getFirst();
            if (OtpUtils.isBlank(username)) return new PhoneLookupResult(Optional.empty(), false);

            UserModel user = context.getSession().users()
                    .getUserByUsername(context.getRealm(), username);

            return (user != null && user.isEnabled())
                    ? new PhoneLookupResult(Optional.of(user), false)
                    : new PhoneLookupResult(Optional.empty(), false);

        } catch (NoResultException e) {
            return new PhoneLookupResult(Optional.empty(), false);
        } catch (Exception e) {
            LOG.errorf(e, "DB lookup failed for phone=%s realm=%s",
                    OtpUtils.maskPhone(phone), context.getRealm().getName());
            return new PhoneLookupResult(Optional.empty(), true);
        }
    }

    private boolean isOtpStillValid(AuthenticationSessionModel session) {
        String raw = session.getAuthNote(NOTE_CREATED_AT);
        if (raw == null) return false;
        try {
            long createdAt = Long.parseLong(raw);
            return (Instant.now().getEpochSecond() - createdAt) < OTP_TTL_SECONDS;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void bindUserFromSession(
            AuthenticationFlowContext context,
            AuthenticationSessionModel session) {
        String userId = session.getAuthNote(NOTE_USER_ID);
        if (OtpUtils.isBlank(userId)) {
            return;
        }
        UserModel user = context.getSession().users().getUserById(context.getRealm(), userId);
        if (user != null && user.isEnabled()) {
            context.setUser(user);
        }
    }

    private String resolvePhoneFromSessionUser(
            AuthenticationFlowContext context,
            AuthenticationSessionModel session) {
        String userId = session.getAuthNote(NOTE_USER_ID);
        if (OtpUtils.isBlank(userId)) {
            return null;
        }
        UserModel user = context.getSession().users().getUserById(context.getRealm(), userId);
        if (user == null || !user.isEnabled()) {
            return null;
        }
        return normalizePhone(user.getFirstAttribute("phone"));
    }

    private void clearAuthNotes(AuthenticationSessionModel session) {
        session.removeAuthNote(NOTE_CODE_HASH);
        session.removeAuthNote(NOTE_CREATED_AT);
        session.removeAuthNote(NOTE_ATTEMPTS);
        session.removeAuthNote(NOTE_TOTAL_ATTEMPTS);
        session.removeAuthNote(NOTE_USER_ID);
        session.removeAuthNote(NOTE_RESEND_COUNT);
    }

    private static String generateOtp() {
        return String.format("%0" + OTP_DIGITS + "d", RANDOM.nextInt(OTP_BOUND));
    }

    private static String normalizePhone(String phone) {
        String s = phone.replaceAll("[\\s.\\-()]", "");
        if (s.startsWith("+84")) return "0" + s.substring(3);
        if (s.startsWith("84")) return "0" + s.substring(2);
        return s;
    }

    private static boolean isTrue(MultivaluedMap<String, String> form, String key) {
        return Boolean.parseBoolean(form.getFirst(key));
    }


    @Override
    public boolean requiresUser() {
        return false;
    }

    @Override
    public boolean configuredFor(KeycloakSession s, RealmModel r, UserModel u) {
        return true;
    }

    @Override
    public void setRequiredActions(KeycloakSession s, RealmModel r, UserModel u) {
    }

    @Override
    public void close() {
    }

    private record OtpSessionState(
            String codeHash,
            long createdAt,
            int attempts,
            int totalAttempts,
            String userId) {

        static OtpSessionState from(AuthenticationSessionModel session) {
            String codeHash = session.getAuthNote(NOTE_CODE_HASH);
            String createdAt = session.getAuthNote(NOTE_CREATED_AT);
            String userId = session.getAuthNote(NOTE_USER_ID);

            if (OtpUtils.isBlank(codeHash) || OtpUtils.isBlank(createdAt) || OtpUtils.isBlank(userId)) {
                return null;
            }

            try {
                return new OtpSessionState(
                        codeHash,
                        Long.parseLong(createdAt),
                        OtpUtils.parseIntNote(session, NOTE_ATTEMPTS, 0),
                        OtpUtils.parseIntNote(session, NOTE_TOTAL_ATTEMPTS, 0),
                        userId);
            } catch (NumberFormatException e) {
                return null;
            }
        }

        boolean isExpired() {
            return (Instant.now().getEpochSecond() - createdAt) >= OTP_TTL_SECONDS;
        }
    }

    private record PhoneLookupResult(Optional<UserModel> user, boolean lookupFailed) {
    }
}
