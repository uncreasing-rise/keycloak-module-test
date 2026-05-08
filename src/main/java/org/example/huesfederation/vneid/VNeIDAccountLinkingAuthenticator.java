package org.example.huesfederation.vneid;

import org.jboss.logging.Logger;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.Authenticator;
import java.lang.reflect.Method;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.sessions.AuthenticationSessionModel;

/**
 * Authenticator that attempts to automatically link a VNeID brokered identity
 * to an existing local user using the CCCD (citizen identifier).
 */
public class VNeIDAccountLinkingAuthenticator implements Authenticator {

    private static final Logger logger = Logger.getLogger(VNeIDAccountLinkingAuthenticator.class);

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        AuthenticationSessionModel authSession = context.getAuthenticationSession();

        // Attempt to read the serialized brokered identity context via reflection
        // (compatibility across Keycloak versions). Fall back to auth notes if unavailable.
        String cccd = null;
        try {
            Class<?> sClass = Class.forName("org.keycloak.broker.provider.util.SerializedBrokeredIdentityContext");
            Method read = sClass.getMethod("readFromAuthenticationSession", AuthenticationSessionModel.class, String.class);
            Object brokerCtx = read.invoke(null, authSession, "BROKERED_CONTEXT");
            if (brokerCtx != null) {
                Method getUserAttr = brokerCtx.getClass().getMethod("getUserAttribute", String.class);
                Object attr = getUserAttr.invoke(brokerCtx, VNeIDIdentityProvider.VNEID_CCCD);
                if (attr != null) cccd = attr.toString();
            }
        } catch (ClassNotFoundException ignored) {
            // SerializedBrokeredIdentityContext not present in this Keycloak version; use auth-note fallback
        } catch (Exception e) {
            logger.debug("Failed to read brokered context via reflection", e);
        }

        // Fallback: identity provider may have stored CCCD as an authentication note
        if (cccd == null) {
            cccd = authSession.getAuthNote(VNeIDIdentityProvider.VNEID_CCCD);
        }
        
        if (cccd == null || cccd.isBlank()) {
            logger.error("VNeID identity does not contain a CCCD attribute. Linking impossible.");
            context.failure(AuthenticationFlowError.INVALID_CREDENTIALS);
            return;
        }

        logger.debugf("Attempting to auto-link VNeID identity with CCCD: %s", cccd);

        // Lookup local user by CCCD (stored as username in this deployment)
        UserModel existingUser = context.getSession().users().getUserByUsername(context.getRealm(), cccd);

        if (existingUser != null) {
            logger.infof("Found existing Hue-S user for CCCD: %s. Linking VNeID identity...", cccd);
            
            // Associate the brokered identity with the located local user
            context.setUser(existingUser);
            context.success();
        } else {
            logger.infof("No existing Hue-S user found for CCCD: %s. Proceeding to registration flow.", cccd);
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
