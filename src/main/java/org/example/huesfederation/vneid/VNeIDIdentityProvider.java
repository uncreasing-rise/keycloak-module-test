package org.example.huesfederation.vneid;

import org.jboss.logging.Logger;
import org.keycloak.broker.oidc.OIDCIdentityProvider;
import org.keycloak.broker.oidc.OIDCIdentityProviderConfig;
import org.keycloak.broker.provider.BrokeredIdentityContext;
import org.keycloak.broker.provider.IdentityBrokerException;
import org.keycloak.models.KeycloakSession;

/**
 * Identity provider implementation for VNeID.
 * Extracts the citizen identifier and exposes it as a user attribute for downstream flows.
 */
public class VNeIDIdentityProvider extends OIDCIdentityProvider {

    private static final Logger logger = Logger.getLogger(VNeIDIdentityProvider.class);

    // Attribute key for CCCD (citizen identifier)
    public static final String VNEID_CCCD = "VNEID_CCCD";

    public VNeIDIdentityProvider(KeycloakSession session, OIDCIdentityProviderConfig config) {
        super(session, config);
    }

    @Override
    public BrokeredIdentityContext getFederatedIdentity(String response) {
        logger.debug("Processing federated identity from VNeID");
        try {
            // Perform standard OIDC parsing via the superclass
            BrokeredIdentityContext context = super.getFederatedIdentity(response);

            // Extract the citizen identifier (subject) and record it as an attribute
            // In VNeID OIDC, the 'sub' claim represents the unique citizen identifier
            String cccd = context.getId(); 
            context.setUserAttribute(VNEID_CCCD, cccd);
            
            logger.debugf("Successfully identified VNeID user with CCCD: %s", cccd);
            return context;
        } catch (Exception e) {
            logger.error("Failed to parse VNeID identity payload", e);
            throw new IdentityBrokerException("Security handshake with VNeID failed", e);
        }
    }
}
