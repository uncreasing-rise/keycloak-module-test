package org.example.huesfederation.vneid;

import org.jboss.logging.Logger;
import org.keycloak.broker.oidc.OIDCIdentityProvider;
import org.keycloak.broker.oidc.OIDCIdentityProviderConfig;
import org.keycloak.broker.provider.BrokeredIdentityContext;
import org.keycloak.broker.provider.IdentityBrokerException;
import org.keycloak.models.KeycloakSession;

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
            BrokeredIdentityContext context = super.getFederatedIdentity(response);

            String cccd = context.getId();
            context.setUserAttribute(VNEID_CCCD, cccd);
            
            logger.debug("Successfully identified VNeID user and mapped broker attributes");
            return context;
        } catch (RuntimeException e) {
            logger.error("Failed to parse VNeID identity payload", e);
            throw new IdentityBrokerException("Security handshake with VNeID failed", e);
        }
    }
}
