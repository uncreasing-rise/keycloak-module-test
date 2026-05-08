package org.example.huesfederation.jpa;

import org.jboss.logging.Logger;
import org.keycloak.Config;
import org.keycloak.connections.jpa.entityprovider.JpaEntityProvider;
import org.keycloak.connections.jpa.entityprovider.JpaEntityProviderFactory;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;

/**
 * Factory for Hues JPA Entity Provider.
 * Registers custom entities into Keycloak's Persistence Unit.
 */
public class HuesJpaEntityProviderFactory implements JpaEntityProviderFactory {

    private static final Logger logger = Logger.getLogger(HuesJpaEntityProviderFactory.class);
    public static final String PROVIDER_ID = "hues-jpa-entity-provider";

    @Override
    public JpaEntityProvider create(KeycloakSession session) {
        return new HuesJpaEntityProvider();
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public void init(Config.Scope config) {
        logger.debug("Initializing HuesJpaEntityProviderFactory");
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
        logger.debug("Post-initializing HuesJpaEntityProviderFactory");
    }

    @Override
    public void close() {
        logger.debug("Closing HuesJpaEntityProviderFactory");
    }
}
