package org.example.huesfederation.qr;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import org.example.huesfederation.jpa.entities.HuesUserEntity;
import org.example.huesfederation.storage.HuesPasswordVerifier;
import org.example.huesfederation.vneid.CccdUtils;
import org.jboss.logging.Logger;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.Authenticator;
import org.keycloak.connections.jpa.JpaConnectionProvider;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserCredentialModel;
import org.keycloak.models.UserModel;
import org.keycloak.sessions.AuthenticationSessionModel;

import java.time.Instant;
import java.util.UUID;

public class QrLoginAuthenticator implements Authenticator {

    private static final Logger logger = Logger.getLogger(QrLoginAuthenticator.class);

    public static final String AUTH_NOTE_QR_SECRET = "QR_LOGIN_SECRET";
    public static final String AUTH_NOTE_QR_AUTHENTICATED = "QR_LOGIN_AUTHENTICATED";
    public static final String AUTH_NOTE_QR_USER_ID = "QR_LOGIN_USER_ID";
    public static final String AUTH_NOTE_QR_CREATED_AT = "QR_LOGIN_CREATED_AT";

    private static final String FORM_MODE = "form";
    private static final String OTP_FALLTHROUGH_MODE = "otp";
    private static final String QR_CHECK = "1";

    public static final long QR_MAX_AGE_SECONDS = 120;

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        AuthenticationSessionModel authSession = context.getAuthenticationSession();
        String secret = ensureQrSecret(authSession);

        logger.debugf("Initiating combined form/QR login for session %s",
                authSession.getParentSession().getId());

        context.forceChallenge(buildLoginResponse(context, authSession, secret));
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        AuthenticationSessionModel authSession = context.getAuthenticationSession();
        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();

        String loginMethod = formData.getFirst("login_method");
        if (FORM_MODE.equals(loginMethod)) {
            handlePasswordLogin(context, authSession, formData);
            return;
        }
        if (OTP_FALLTHROUGH_MODE.equals(loginMethod)) {
            clearQRNotes(authSession);
            context.attempted();
            return;
        }

        handleQrPoll(context, authSession, QR_CHECK.equals(formData.getFirst("qr_check")), formData);
    }

    private void handlePasswordLogin(AuthenticationFlowContext context,
                                     AuthenticationSessionModel authSession,
                                     MultivaluedMap<String, String> formData) {
        String identifier = trimToNull(formData.getFirst("identifier"));
        String password = formData.getFirst("password");

        if (identifier == null || password == null || password.isBlank()) {
            failFormChallenge(context, authSession, "loginRequired", identifier);
            return;
        }

        IdentifierLookup lookup = resolveIdentifier(identifier);
        if (lookup == null) {
            if (tryLocalUsernameLogin(context, authSession, identifier, password)) {
                return;
            }
            failFormChallenge(context, authSession, "identifierInvalid", identifier);
            return;
        }

        HuesUserEntity huesUser = findHuesUserByIdentifier(context, lookup.cccd(), lookup.phone());
        if (huesUser == null || !huesUser.isEnabled()
                || !HuesPasswordVerifier.verify(password, huesUser.getPasswordHash())) {
            logger.debugf("Form login failed for identifier %s", maskIdentifier(lookup));
            failFormChallenge(context, authSession, "loginInvalid", identifier);
            return;
        }

        UserModel user = context.getSession().users().getUserByUsername(context.getRealm(), huesUser.getUsername());
        if (user == null || !user.isEnabled()) {
            logger.warnf("Hues user %s matched credentials but could not be resolved by Keycloak",
                    huesUser.getUsername());
            context.failure(AuthenticationFlowError.INVALID_USER);
            return;
        }

        logger.infof("Form login successful for user %s", user.getUsername());
        clearQRNotes(authSession);
        context.setUser(user);
        context.success();
    }

    private boolean tryLocalUsernameLogin(AuthenticationFlowContext context,
                                          AuthenticationSessionModel authSession,
                                          String username,
                                          String password) {
        UserModel localUser = context.getSession().users().getUserByUsername(context.getRealm(), username);
        if (localUser == null || !localUser.isEnabled()) {
            return false;
        }

        boolean valid = localUser.credentialManager().isValid(UserCredentialModel.password(password));

        if (!valid) {
            return false;
        }

        logger.infof("Form login successful for local user %s", localUser.getUsername());
        clearQRNotes(authSession);
        context.setUser(localUser);
        context.success();
        return true;
    }

    private void handleQrPoll(AuthenticationFlowContext context,
                              AuthenticationSessionModel authSession,
                              boolean isAjaxPolling,
                              MultivaluedMap<String, String> formData) {
        logger.debugf("QR action - isAjaxPolling=%s", isAjaxPolling);

        if (isQRExpired(authSession)) {
            logger.info("QR code expired - regenerating");
            clearQRNotes(authSession);

            String newSecret = ensureQrSecret(authSession);
            if (isAjaxPolling) {
                context.challenge(jsonResponse(Response.Status.GONE, "{\"status\":\"expired\"}"));
            } else {
                context.forceChallenge(buildLoginResponse(context, authSession, newSecret, "qrExpired", null));
            }
            return;
        }

        if ("true".equals(authSession.getAuthNote(AUTH_NOTE_QR_AUTHENTICATED))) {
            String storedSecret = authSession.getAuthNote(AUTH_NOTE_QR_SECRET);
            String claimedSecret = formData.getFirst("qr_secret");

            if (claimedSecret != null && !claimedSecret.equals(storedSecret)) {
                logger.warn("QR secret mismatch - possible session fixation attempt");
                context.failure(AuthenticationFlowError.INVALID_CREDENTIALS);
                return;
            }

            String userId = authSession.getAuthNote(AUTH_NOTE_QR_USER_ID);
            UserModel user = context.getSession().users().getUserById(context.getRealm(), userId);

            if (user != null && user.isEnabled()) {
                logger.infof("QR login successful for user %s", user.getUsername());
                clearQRNotes(authSession);
                context.setUser(user);
                context.success();
            } else {
                logger.warnf("QR login failed - user %s not found or disabled", userId);
                context.failure(AuthenticationFlowError.INVALID_USER);
            }

            return;
        }

        if (isAjaxPolling) {
            context.challenge(jsonResponse(Response.Status.OK, "{\"status\":\"pending\"}"));
        } else {
            showExistingChallenge(context, authSession);
        }
    }

    private HuesUserEntity findHuesUserByIdentifier(AuthenticationFlowContext context, String cccd, String phone) {
        try {
            EntityManager em = context.getSession()
                    .getProvider(JpaConnectionProvider.class)
                    .getEntityManager();

            if (cccd != null) {
                return em.createQuery("""
                                SELECT u FROM HuesUserEntity u
                                WHERE u.citizenId = :cccd
                                """, HuesUserEntity.class)
                        .setParameter("cccd", cccd)
                        .setMaxResults(1)
                        .getResultStream()
                        .findFirst()
                        .orElse(null);
            }

            if (phone != null) {
                return em.createQuery("""
                                SELECT u FROM HuesUserEntity u
                                WHERE u.phone = :phone
                                """, HuesUserEntity.class)
                        .setParameter("phone", phone)
                        .setMaxResults(1)
                        .getResultStream()
                        .findFirst()
                        .orElse(null);
            }

            return null;
        } catch (PersistenceException e) {
            logger.error("Failed to resolve Hues user for form login", e);
            return null;
        }
    }

    private void failFormChallenge(AuthenticationFlowContext context,
                                   AuthenticationSessionModel authSession,
                                   String errorKey,
                                   String submittedIdentifier) {
        String secret = ensureQrSecret(authSession);
        Response challenge = buildLoginResponse(context, authSession, secret, errorKey, submittedIdentifier);
        context.failureChallenge(AuthenticationFlowError.INVALID_CREDENTIALS, challenge);
    }

    private Response jsonResponse(Response.Status status, String json) {
        return Response.status(status)
                .entity(json)
                .type(MediaType.APPLICATION_JSON)
                .build();
    }

    private void showExistingChallenge(AuthenticationFlowContext context,
                                       AuthenticationSessionModel authSession) {
        String existingSecret = authSession.getAuthNote(AUTH_NOTE_QR_SECRET);
        if (existingSecret == null) {
            authenticate(context);
            return;
        }
        context.forceChallenge(buildLoginResponse(context, authSession, existingSecret));
    }

    private Response buildLoginResponse(AuthenticationFlowContext context,
                                        AuthenticationSessionModel authSession,
                                        String secret) {
        return buildLoginResponse(context, authSession, secret, null, null);
    }

    private Response buildLoginResponse(AuthenticationFlowContext context,
                                        AuthenticationSessionModel authSession,
                                        String secret,
                                        String errorKey,
                                        String submittedIdentifier) {
        LoginFormsProvider form = context.form()
                .setAttribute("rootSessionId", authSession.getParentSession().getId())
                .setAttribute("tabId", authSession.getTabId())
                .setAttribute("clientId", authSession.getClient().getClientId())
                .setAttribute("qrSecret", secret)
                .setAttribute("qrMaxAgeSeconds", QR_MAX_AGE_SECONDS)
                .setAttribute("submittedIdentifier", submittedIdentifier == null ? "" : submittedIdentifier);

        if (errorKey != null) {
            form.setError(errorKey);
        }

        return form.createForm("qr-login.ftl");
    }

    private String ensureQrSecret(AuthenticationSessionModel authSession) {
        String secret = authSession.getAuthNote(AUTH_NOTE_QR_SECRET);
        if (secret == null || secret.isBlank() || isQRExpired(authSession)) {
            clearQRNotes(authSession);
            secret = UUID.randomUUID().toString();
            authSession.setAuthNote(AUTH_NOTE_QR_SECRET, secret);
            authSession.setAuthNote(AUTH_NOTE_QR_CREATED_AT, String.valueOf(Instant.now().getEpochSecond()));
        }
        return secret;
    }

    public static boolean isQRExpired(AuthenticationSessionModel authSession) {
        String createdAtStr = authSession.getAuthNote(AUTH_NOTE_QR_CREATED_AT);
        if (createdAtStr == null) return false;
        try {
            long createdAt = Long.parseLong(createdAtStr);
            return (Instant.now().getEpochSecond() - createdAt) > QR_MAX_AGE_SECONDS;
        } catch (NumberFormatException e) {
            Logger.getLogger(QrLoginAuthenticator.class)
                    .warn("Could not parse QR_LOGIN_CREATED_AT - treating as expired");
            return true;
        }
    }

    private void clearQRNotes(AuthenticationSessionModel authSession) {
        authSession.removeAuthNote(AUTH_NOTE_QR_SECRET);
        authSession.removeAuthNote(AUTH_NOTE_QR_AUTHENTICATED);
        authSession.removeAuthNote(AUTH_NOTE_QR_USER_ID);
        authSession.removeAuthNote(AUTH_NOTE_QR_CREATED_AT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizePhone(String phone) {
        String value = trimToNull(phone);
        if (value == null) {
            return null;
        }

        String normalized = value.replaceAll("[\\s.\\-()]", "");
        if (normalized.startsWith("+84")) {
            return "0" + normalized.substring(3);
        }
        if (normalized.startsWith("84") && normalized.length() >= 10) {
            return "0" + normalized.substring(2);
        }
        return normalized;
    }

    private boolean isValidPhone(String phone) {
        return phone != null && phone.matches("^0\\d{9,10}$");
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 4) {
            return "****";
        }
        return "***" + phone.substring(phone.length() - 4);
    }

    private IdentifierLookup resolveIdentifier(String identifier) {
        if (CccdUtils.isValid(identifier)) {
            return new IdentifierLookup(identifier, null);
        }

        String normalizedPhone = normalizePhone(identifier);
        if (isValidPhone(normalizedPhone)) {
            return new IdentifierLookup(null, normalizedPhone);
        }

        return null;
    }

    private String maskIdentifier(IdentifierLookup lookup) {
        if (lookup.cccd() != null) {
            return CccdUtils.mask(lookup.cccd());
        }
        return maskPhone(lookup.phone());
    }

    private record IdentifierLookup(String cccd, String phone) {
    }

    @Override
    public boolean requiresUser() {
        return false;
    }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) {
        return true;
    }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {
    }

    @Override
    public void close() {
    }
}
