package org.example.huesfederation.vneid;

import org.jboss.logging.Logger;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.authenticators.broker.AbstractIdpAuthenticator;
import org.keycloak.authentication.authenticators.broker.util.SerializedBrokeredIdentityContext;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.sessions.AuthenticationSessionModel;

public class VNeIDAccountLinkingAuthenticator implements Authenticator {

    private static final Logger logger = Logger.getLogger(VNeIDAccountLinkingAuthenticator.class);

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        AuthenticationSessionModel authSession = context.getAuthenticationSession();

        String cccd = null;
        SerializedBrokeredIdentityContext brokerCtx = SerializedBrokeredIdentityContext.readFromAuthenticationSession(
                authSession,
                AbstractIdpAuthenticator.BROKERED_CONTEXT_NOTE
        );
        if (brokerCtx != null) {
            cccd = brokerCtx.getFirstAttribute(VNeIDIdentityProvider.VNEID_CCCD);
        }

        if (cccd == null) {
            cccd = authSession.getAuthNote(VNeIDIdentityProvider.VNEID_CCCD);
        }
        
        if (cccd == null || cccd.isBlank()) {
            logger.error("VNeID identity does not contain a CCCD attribute. Linking impossible.");
            context.failure(AuthenticationFlowError.INVALID_CREDENTIALS);
            return;
        }

        logger.debug("Attempting to auto-link VNeID identity using brokered citizen identifier");

        UserModel existingUser = context.getSession().users().getUserByUsername(context.getRealm(), cccd);

        if (existingUser == null) {
            existingUser = context.getSession().users()
                    .searchForUserByUserAttributeStream(context.getRealm(), VNeIDIdentityProvider.VNEID_CCCD, cccd)
                    .findFirst()
                    .orElse(null);
        }

        if (existingUser != null) {
            if (!existingUser.isEnabled()) {
                logger.warn("Found matching Hue-S user account, but it is disabled. Linking denied.");
                context.failure(AuthenticationFlowError.USER_DISABLED);
                return;
            }

            logger.info("Found existing Hue-S user. Linking VNeID identity.");
            
            context.setUser(existingUser);
            context.success();
        } else {
            logger.info("No existing Hue-S user found. Proceeding to registration flow.");
            context.attempted();
        }
    }

    @Override
    public void action(AuthenticationFlowContext context) {}

    @Override
    public boolean requiresUser() { return false; }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) { return true; }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {}

    @Override
    public void close() {}
}
