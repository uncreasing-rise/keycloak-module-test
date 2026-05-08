package org.example.huesfederation.qr;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.sessions.AuthenticationSessionModel;

import java.time.Instant;
import java.util.UUID;

public class QrLoginAuthenticator implements Authenticator {

    private static final Logger logger = Logger.getLogger(QrLoginAuthenticator.class);

    public static final String AUTH_NOTE_QR_SECRET        = "QR_LOGIN_SECRET";
    public static final String AUTH_NOTE_QR_AUTHENTICATED = "QR_LOGIN_AUTHENTICATED";
    public static final String AUTH_NOTE_QR_USER_ID       = "QR_LOGIN_USER_ID";
    public static final String AUTH_NOTE_QR_CREATED_AT    = "QR_LOGIN_CREATED_AT";

    /**
     * Maximum lifetime of a QR code in seconds.
     * Public so that QRLoginResource shares the same constant — single source of truth.
     */
    public static final long QR_MAX_AGE_SECONDS = 120;

    // -------------------------------------------------------------------------
    // Entry point
    // -------------------------------------------------------------------------

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        String secret = UUID.randomUUID().toString();
        long   now    = Instant.now().getEpochSecond();

        AuthenticationSessionModel authSession = context.getAuthenticationSession();
        authSession.setAuthNote(AUTH_NOTE_QR_SECRET,     secret);
        authSession.setAuthNote(AUTH_NOTE_QR_CREATED_AT, String.valueOf(now));

        logger.debugf("Initiating QR login for session %s", authSession.getParentSession().getId());

        context.forceChallenge(buildQRResponse(context, authSession, secret));
    }

    // -------------------------------------------------------------------------
    // Action – browser form submit / AJAX poll
    // -------------------------------------------------------------------------

    @Override
    public void action(AuthenticationFlowContext context) {
        AuthenticationSessionModel authSession = context.getAuthenticationSession();

        String qrCheck = context.getHttpRequest().getDecodedFormParameters().getFirst("qr_check");
        boolean isAjaxPolling = "1".equals(qrCheck);

        logger.debugf("QR action – isAjaxPolling=%s", isAjaxPolling);

        // 1. Expiry check
        if (isQRExpired(authSession)) {
            logger.info("QR code expired – regenerating");
            clearQRNotes(authSession);

            String newSecret = UUID.randomUUID().toString();
            authSession.setAuthNote(AUTH_NOTE_QR_SECRET,     newSecret);
            authSession.setAuthNote(AUTH_NOTE_QR_CREATED_AT, String.valueOf(Instant.now().getEpochSecond()));

            if (isAjaxPolling) {
                // Tell the JS the QR has expired so it can refresh the page
                context.challenge(jsonResponse(Response.Status.GONE, "{\"status\":\"expired\"}"));
            } else {
                context.forceChallenge(
                        context.form()
                                .setError("qrExpired")
                                .setAttribute("rootSessionId", authSession.getParentSession().getId())
                                .setAttribute("tabId",         authSession.getTabId())
                                .setAttribute("clientId",      authSession.getClient().getClientId())
                                .setAttribute("qrSecret",      newSecret)
                                .createForm("qr-login.ftl")
                );
            }
            return;
        }

        // 2. Check if mobile has confirmed
        if ("true".equals(authSession.getAuthNote(AUTH_NOTE_QR_AUTHENTICATED))) {

            // Defence-in-depth secret check
            String storedSecret  = authSession.getAuthNote(AUTH_NOTE_QR_SECRET);
            String claimedSecret = context.getHttpRequest()
                    .getDecodedFormParameters().getFirst("qr_secret");

            if (claimedSecret != null && !claimedSecret.equals(storedSecret)) {
                logger.warn("QR secret mismatch – possible session fixation attempt");
                context.failure(AuthenticationFlowError.INVALID_CREDENTIALS);
                return;
            }

            String    userId = authSession.getAuthNote(AUTH_NOTE_QR_USER_ID);
            UserModel user   = context.getSession().users()
                    .getUserById(context.getRealm(), userId);

            if (user != null && user.isEnabled()) {
                logger.infof("QR Login successful for user %s", user.getUsername());
                context.setUser(user);
                context.success();
            } else {
                logger.warnf("QR Login failed – user %s not found or disabled", userId);
                context.failure(AuthenticationFlowError.INVALID_USER);
            }

        } else {
            // 3. Not yet confirmed
            if (isAjaxPolling) {
                // FIX: Must set Content-Type — Keycloak's DefaultSecurityHeadersProvider
                // throws HTTP 500 if MediaType is missing on /login-actions/authenticate.
                context.challenge(jsonResponse(Response.Status.OK, "{\"status\":\"pending\"}"));
            } else {
                // Normal page reload — reuse existing secret so phone scan stays valid
                showExistingChallenge(context, authSession);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Builds a JSON response WITH Content-Type set.
     * This is mandatory for Keycloak's security headers filter on
     * the /login-actions/authenticate path — missing MediaType causes HTTP 500.
     */
    private Response jsonResponse(Response.Status status, String json) {
        return Response.status(status)
                .entity(json)
                .type(MediaType.APPLICATION_JSON)   // ← the critical fix
                .build();
    }

    private void showExistingChallenge(AuthenticationFlowContext context,
                                       AuthenticationSessionModel authSession) {
        String existingSecret = authSession.getAuthNote(AUTH_NOTE_QR_SECRET);
        if (existingSecret == null) {
            authenticate(context);
            return;
        }
        context.forceChallenge(buildQRResponse(context, authSession, existingSecret));
    }

    private Response buildQRResponse(AuthenticationFlowContext context,
                                     AuthenticationSessionModel authSession,
                                     String secret) {
        return context.form()
                .setAttribute("rootSessionId", authSession.getParentSession().getId())
                .setAttribute("tabId",         authSession.getTabId())
                .setAttribute("clientId",      authSession.getClient().getClientId())
                .setAttribute("qrSecret",      secret)
                .createForm("qr-login.ftl");
    }

    /**
     * Returns true if the QR code is older than {@link #QR_MAX_AGE_SECONDS}.
     * Static so QRLoginResource can call it directly — shared logic, single source.
     */
    public static boolean isQRExpired(AuthenticationSessionModel authSession) {
        String createdAtStr = authSession.getAuthNote(AUTH_NOTE_QR_CREATED_AT);
        if (createdAtStr == null) return false;
        try {
            long createdAt = Long.parseLong(createdAtStr);
            return (Instant.now().getEpochSecond() - createdAt) > QR_MAX_AGE_SECONDS;
        } catch (NumberFormatException e) {
            Logger.getLogger(QrLoginAuthenticator.class)
                    .warn("Could not parse QR_LOGIN_CREATED_AT – treating as expired");
            return true;
        }
    }

    private void clearQRNotes(AuthenticationSessionModel authSession) {
        authSession.removeAuthNote(AUTH_NOTE_QR_SECRET);
        authSession.removeAuthNote(AUTH_NOTE_QR_AUTHENTICATED);
        authSession.removeAuthNote(AUTH_NOTE_QR_USER_ID);
        authSession.removeAuthNote(AUTH_NOTE_QR_CREATED_AT);
    }

    // -------------------------------------------------------------------------
    // Authenticator contract
    // -------------------------------------------------------------------------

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