package org.example.huesfederation.qr;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.keycloak.models.ClientModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.UserModel;
import org.keycloak.services.managers.AppAuthManager;
import org.keycloak.services.managers.AuthenticationManager;
import org.keycloak.sessions.AuthenticationSessionModel;
import org.keycloak.sessions.RootAuthenticationSessionModel;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public class QrLoginResource {

    private static final Logger logger = Logger.getLogger(QrLoginResource.class);

    private final KeycloakSession session;

    public QrLoginResource(KeycloakSession session) {
        this.session = session;
    }

    @GET
    @Path("status")
    @Produces(MediaType.APPLICATION_JSON)
    public Response checkStatus(@QueryParam("rootSessionId") String rootSessionId,
                                @QueryParam("tabId") String tabId,
                                @QueryParam("clientId") String clientId) {
        if (rootSessionId == null || tabId == null || clientId == null) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }

        AuthenticationSessionModel authSession = resolveAuthSession(rootSessionId, tabId, clientId);
        if (authSession == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }

        if (QrLoginAuthenticator.isQRExpired(authSession)) {
            return Response.status(Response.Status.GONE)
                    .entity(Map.of("status", "expired"))
                    .build();
        }

        String authenticated = authSession.getAuthNote(QrLoginAuthenticator.AUTH_NOTE_QR_AUTHENTICATED);
        boolean isDone = "true".equals(authenticated);

        return Response.ok(Map.of("authenticated", isDone, "status", "pending")).build();
    }

    @POST
    @Path("refresh")
    @Produces(MediaType.APPLICATION_JSON)
    public Response refreshQr(@QueryParam("rootSessionId") String rootSessionId,
                              @QueryParam("tabId") String tabId,
                              @QueryParam("clientId") String clientId) {
        if (rootSessionId == null || tabId == null || clientId == null) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }

        AuthenticationSessionModel authSession = resolveAuthSession(rootSessionId, tabId, clientId);
        if (authSession == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }

        String secret = UUID.randomUUID().toString();
        authSession.setAuthNote(QrLoginAuthenticator.AUTH_NOTE_QR_SECRET, secret);
        authSession.removeAuthNote(QrLoginAuthenticator.AUTH_NOTE_QR_AUTHENTICATED);
        authSession.removeAuthNote(QrLoginAuthenticator.AUTH_NOTE_QR_USER_ID);
        authSession.setAuthNote(QrLoginAuthenticator.AUTH_NOTE_QR_CREATED_AT, String.valueOf(Instant.now().getEpochSecond()));

        return Response.ok(Map.of(
                "status", "refreshed",
                "secret", secret,
                "maxAgeSeconds", QrLoginAuthenticator.QR_MAX_AGE_SECONDS
        )).build();
    }

    @POST
    @Path("confirm")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response confirmQR(Map<String, String> data) {
        if (data == null) {
            logger.warn("QR confirm called with empty request body");
            return error(Response.Status.BAD_REQUEST, "missing_body",
                    "Request body must be a JSON object");
        }

        // 1. Authenticate the caller (the Mobile App) via Bearer token
        AuthenticationManager.AuthResult auth = new AppAuthManager.BearerTokenAuthenticator(session)
                .setRealm(session.getContext().getRealm())
                .authenticate();

        if (auth == null) {
            return error(Response.Status.UNAUTHORIZED, "unauthorized", "Missing or invalid bearer token");
        }

        UserModel mobileUser = auth.user();
        logger.infof("Mobile user %s is confirming a QR login", mobileUser.getUsername());

        // 2. Extract and validate scanned data
        String rootSessionId = data.get("rootSessionId");
        String tabId         = data.get("tabId");
        String clientId      = data.get("clientId");
        String secret        = data.get("secret");

        if (rootSessionId == null || tabId == null || clientId == null || secret == null) {
            logger.warnf("QR confirm called with missing parameters: rootSessionId=%s tabId=%s clientId=%s secret=%s",
                    rootSessionId, tabId, clientId, secret != null ? "[present]" : "null");
            return error(Response.Status.BAD_REQUEST, "missing_parameters",
                    "rootSessionId, tabId, clientId and secret are all required");
        }

        // 3. Resolve the pending browser session
        RootAuthenticationSessionModel rootAuthSession = session.authenticationSessions()
                .getRootAuthenticationSession(session.getContext().getRealm(), rootSessionId);
        if (rootAuthSession == null) {
            logger.warnf("QR confirm: root session %s not found", rootSessionId);
            return error(Response.Status.NOT_FOUND, "session_not_found",
                    "Browser session not found or already expired");
        }

        ClientModel client = session.getContext().getRealm().getClientByClientId(clientId);
        if (client == null) {
            logger.warnf("QR confirm: client %s not found", clientId);
            return error(Response.Status.NOT_FOUND, "client_not_found", "Client not found");
        }

        AuthenticationSessionModel authSession = rootAuthSession.getAuthenticationSession(client, tabId);
        if (authSession == null) {
            logger.warnf("QR confirm: tab session %s not found in root session %s", tabId, rootSessionId);
            return error(Response.Status.NOT_FOUND, "tab_session_not_found", "Tab session not found");
        }

        // 4. Validate the secret (primary check; authenticator does a secondary check on poll)
        String storedSecret = authSession.getAuthNote(QrLoginAuthenticator.AUTH_NOTE_QR_SECRET);
        if (storedSecret == null || !storedSecret.equals(secret)) {
            logger.warnf("QR secret mismatch for session %s (possible tampering)", rootSessionId);
            return error(Response.Status.FORBIDDEN, "invalid_secret", "QR secret does not match");
        }

        // 5. Check QR code has not expired
        // Delegates to the shared static helper – single source of truth for expiry logic.
        if (QrLoginAuthenticator.isQRExpired(authSession)) {
            logger.warnf("QR confirm: code expired for session %s", rootSessionId);
            return error(Response.Status.GONE, "qr_expired",
                    "QR code has expired, please scan a new one");
        }

        // 6. Guard against duplicate confirmations
        if ("true".equals(authSession.getAuthNote(QrLoginAuthenticator.AUTH_NOTE_QR_AUTHENTICATED))) {
            logger.debugf("QR confirm: session %s was already confirmed – ignoring duplicate request",
                    rootSessionId);
            return Response.ok(Map.of("status", "success", "detail", "already_confirmed")).build();
        }

        // 7. Authorise the browser session
        authSession.setAuthNote(QrLoginAuthenticator.AUTH_NOTE_QR_AUTHENTICATED, "true");
        authSession.setAuthNote(QrLoginAuthenticator.AUTH_NOTE_QR_USER_ID, mobileUser.getId());

        logger.infof("QR Login confirmed: browser session %s authorised by mobile user %s",
                rootSessionId, mobileUser.getUsername());

        return Response.ok(Map.of("status", "success")).build();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Builds a consistent JSON error response. */
    private Response error(Response.Status status, String code, String message) {
        return Response.status(status)
                .entity(Map.of("error", code, "message", message))
                .build();
    }

    private AuthenticationSessionModel resolveAuthSession(String rootSessionId, String tabId, String clientId) {
        RootAuthenticationSessionModel rootAuthSession = session.authenticationSessions()
                .getRootAuthenticationSession(session.getContext().getRealm(), rootSessionId);
        if (rootAuthSession == null) {
            return null;
        }

        ClientModel client = session.getContext().getRealm().getClientByClientId(clientId);
        if (client == null) {
            return null;
        }

        return rootAuthSession.getAuthenticationSession(client, tabId);
    }
}
