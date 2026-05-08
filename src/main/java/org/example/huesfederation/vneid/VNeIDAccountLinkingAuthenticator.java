package org.example.huesfederation.vneid;

import org.jboss.logging.Logger;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.authenticators.broker.AbstractIdpAuthenticator;
import org.keycloak.authentication.authenticators.broker.util.SerializedBrokeredIdentityContext;
import org.keycloak.models.*;
import org.keycloak.models.ModelDuplicateException;
import org.keycloak.sessions.AuthenticationSessionModel;

import java.util.List;

/**
 * Keycloak custom authenticator that auto-links an incoming VNeID identity
 * to an existing Hue-S account using the citizen's CCCD number.
 *
 * <h2>Flow</h2>
 * <ol>
 *   <li>Resolve CCCD from the brokered-identity context (preferred) or the
 *       auth-session note (fallback).</li>
 *   <li>Validate CCCD format (12 digits).</li>
 *   <li>Lookup local user — fast path (username) then slow path (attribute),
 *       with duplicate detection on the slow path.</li>
 *   <li>Found + enabled  → persist/skip federated link → {@code success()}.</li>
 *   <li>Found + disabled → {@code failure(USER_DISABLED)}.</li>
 *   <li>Duplicate        → {@code failure(IDENTITY_PROVIDER_ERROR)}.</li>
 *   <li>Not found        → {@code attempted()} to continue to registration.</li>
 * </ol>
 *
 * <h2>PII policy</h2>
 * CCCD values are <em>never</em> logged in clear text;
 * {@link CccdUtils#mask} is applied before every log statement.
 */
public class VNeIDAccountLinkingAuthenticator implements Authenticator {

    private static final Logger LOG =
            Logger.getLogger(VNeIDAccountLinkingAuthenticator.class);

    // -------------------------------------------------------------------------
    // Authenticator contract
    // -------------------------------------------------------------------------

    @Override
    public void authenticate(AuthenticationFlowContext context) {

        AuthenticationSessionModel authSession = context.getAuthenticationSession();

        // Read broker context once — reused for CCCD resolution and link persistence.
        SerializedBrokeredIdentityContext brokerCtx =
                SerializedBrokeredIdentityContext.readFromAuthenticationSession(
                        authSession,
                        AbstractIdpAuthenticator.BROKERED_CONTEXT_NOTE
                );

        String cccd = resolveCccd(authSession, brokerCtx);

        if (!CccdUtils.isValid(cccd)) {
            LOG.error("VNeID identity is missing or carries an invalid CCCD — linking aborted.");
            context.failure(AuthenticationFlowError.IDENTITY_PROVIDER_ERROR);
            return;
        }

        String maskedCccd = CccdUtils.mask(cccd);
        LOG.debugf("Attempting VNeID account linking for citizen=%s", maskedCccd);

        switch (findUser(context, cccd)) {

            case LookupResult.NotFound() -> {
                LOG.infof(
                        "No Hue-S account found for citizen=%s — forwarding to registration.",
                        maskedCccd
                );
                context.attempted();
            }

            case LookupResult.Duplicate() -> {
                // Data integrity violation: two accounts share the same CCCD.
                // Block login — never silently pick one account over the other.
                LOG.errorf(
                        "Data integrity violation: multiple Hue-S accounts share CCCD=%s — login blocked.",
                        maskedCccd
                );
                context.failure(AuthenticationFlowError.IDENTITY_PROVIDER_ERROR);
            }

            case LookupResult.Found(UserModel user) ->
                    handleFoundUser(context, user, brokerCtx, maskedCccd);
        }
    }

    /**
     * Not used — this authenticator never issues a challenge.
     * Explicit guard prevents silent mis-wiring in the authentication flow.
     */
    @Override
    public void action(AuthenticationFlowContext context) {
        LOG.warn("Unexpected action() invocation on VNeIDAccountLinkingAuthenticator.");
        context.failure(AuthenticationFlowError.INTERNAL_ERROR);
    }

    @Override
    public boolean requiresUser() { return false; }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) { return true; }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) { /* no-op */ }

    @Override
    public void close() { /* stateless */ }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Resolves the CCCD from the brokered identity context (preferred) or the
     * raw auth-session note set by the identity provider (fallback).
     *
     * @param authSession current authentication session
     * @param brokerCtx   brokered identity context; may be {@code null}
     * @return trimmed CCCD, or {@code null} if absent in both sources
     */
    private String resolveCccd(
            AuthenticationSessionModel authSession,
            SerializedBrokeredIdentityContext brokerCtx
    ) {
        if (brokerCtx != null) {
            String fromBroker = brokerCtx.getFirstAttribute(VNeIDIdentityProvider.VNEID_CCCD);
            if (fromBroker != null && !fromBroker.isBlank()) {
                return fromBroker.trim();
            }
        }

        String fromNote = authSession.getAuthNote(VNeIDIdentityProvider.VNEID_CCCD);
        return (fromNote != null) ? fromNote.trim() : null;
    }

    /**
     * Locates a Hue-S {@link UserModel} for the supplied CCCD.
     *
     * <ul>
     *   <li><b>Fast path</b> — username lookup (indexed, O(1)). Applicable
     *       when the provisioning convention sets username = CCCD.</li>
     *   <li><b>Slow path</b> — user-attribute scan (for legacy / migrated
     *       accounts). Limited to 2 results: one → success, two → duplicate.</li>
     * </ul>
     *
     * @param context Keycloak flow context
     * @param cccd    validated CCCD value
     * @return a typed {@link LookupResult} — never {@code null}
     */
    private LookupResult findUser(AuthenticationFlowContext context, String cccd) {

        RealmModel      realm   = context.getRealm();
        KeycloakSession session = context.getSession();

        // Fast path: username == CCCD.
        UserModel byUsername = session.users().getUserByUsername(realm, cccd);
        if (byUsername != null) {
            LOG.debugf("Fast-path match via username for citizen=%s", CccdUtils.mask(cccd));
            return LookupResult.found(byUsername);
        }

        // Slow path: custom user attribute (legacy / migrated accounts).
        // Fetching at most 2 lets us distinguish "unique" from "duplicate"
        // without scanning the entire user table.
        List<UserModel> matches = session.users()
                .searchForUserByUserAttributeStream(
                        realm, VNeIDIdentityProvider.VNEID_CCCD, cccd)
                .limit(2)
                .toList();

        return switch (matches.size()) {
            case 0 -> LookupResult.notFound();
            case 1 -> {
                LOG.debugf("Slow-path match via attribute for citizen=%s", CccdUtils.mask(cccd));
                yield LookupResult.found(matches.getFirst());
            }
            default -> LookupResult.duplicate();
        };
    }

    /**
     * Handles a successfully resolved user: rejects disabled accounts,
     * persists the federated link idempotently, then completes the flow.
     *
     * @param context     Keycloak flow context
     * @param user        resolved local user
     * @param brokerCtx   brokered identity context; may be {@code null} for
     *                    fallback (auth-note) resolutions
     * @param maskedCccd  pre-masked CCCD for logging — never the raw value
     */
    private void handleFoundUser(
            AuthenticationFlowContext context,
            UserModel user,
            SerializedBrokeredIdentityContext brokerCtx,
            String maskedCccd
    ) {
        if (!user.isEnabled()) {
            LOG.warnf("Hue-S account is disabled for citizen=%s — linking denied.", maskedCccd);
            context.failure(AuthenticationFlowError.USER_DISABLED);
            return;
        }

        // Persist the federated link only when broker context is available.
        // When CCCD was resolved via auth-session note (no broker context),
        // the link was presumably already created in a prior session.
        if (brokerCtx != null) {
            persistFederatedLink(context, user, brokerCtx);
        } else {
            LOG.debugf(
                    "No broker context for citizen=%s — skipping federated link persistence.",
                    maskedCccd
            );
        }

        LOG.infof(
                "VNeID identity linked to Hue-S account [userId=%s, citizen=%s].",
                user.getId(), maskedCccd
        );

        context.setUser(user);
        context.success();
    }

    /**
     * Persists a {@link FederatedIdentityModel} linking the Keycloak user to
     * the VNeID provider entry, if one does not already exist.
     *
     * <p>The method is idempotent: a pre-existing link is left unchanged.
     * A {@link ModelDuplicateException} caused by a concurrent request is
     * absorbed gracefully; any other unexpected exception is re-thrown so the
     * flow fails explicitly rather than silently swallowing the error.
     *
     * @param context   Keycloak flow context
     * @param user      the resolved local user
     * @param brokerCtx brokered identity carrying provider metadata
     * @throws RuntimeException on any unexpected persistence failure
     */
    private void persistFederatedLink(
            AuthenticationFlowContext context,
            UserModel user,
            SerializedBrokeredIdentityContext brokerCtx
    ) {
        KeycloakSession session  = context.getSession();
        RealmModel      realm    = context.getRealm();
        String          provider = brokerCtx.getIdentityProviderId();

        // Idempotency check — skip if already linked.
        if (session.users().getFederatedIdentity(realm, user, provider) != null) {
            LOG.debugf(
                    "Federated identity already present for userId=%s provider=%s — no-op.",
                    user.getId(), provider
            );
            return;
        }

        FederatedIdentityModel link = new FederatedIdentityModel(
                provider,
                brokerCtx.getBrokerUserId(),
                brokerCtx.getUsername()
        );

        try {
            session.users().addFederatedIdentity(realm, user, link);
            LOG.debugf(
                    "Federated identity created for userId=%s provider=%s.",
                    user.getId(), provider
            );
        } catch (ModelDuplicateException ex) {
            // Benign race: a concurrent request inserted the link first.
            LOG.debugf(
                    "Race condition — federated link already exists for userId=%s provider=%s.",
                    user.getId(), provider
            );
        } catch (Exception ex) {
            // Unexpected failure (DB error, constraint violation, etc.) —
            // re-throw so the flow fails explicitly, never silently.
            LOG.errorf(
                    ex,
                    "Unexpected error persisting federated link for userId=%s provider=%s.",
                    user.getId(), provider
            );
            throw ex;
        }
    }
}