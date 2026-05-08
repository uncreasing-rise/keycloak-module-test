package org.example.huesfederation.storage;

import org.jboss.logging.Logger;
import org.keycloak.component.ComponentModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.storage.UserStorageProviderFactory;

/**
 * Factory for HuesUserStorageProvider.
 * High-performance configuration for Keycloak User Storage SPI.
 */
public class HuesUserStorageProviderFactory implements UserStorageProviderFactory<HuesUserStorageProvider> {

    private static final Logger logger = Logger.getLogger(HuesUserStorageProviderFactory.class);
    public static final String PROVIDER_ID = "hues-user-federation";

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getHelpText() {
        return "High-performance Hues JPA User Storage Federation";
    }

    @Override
    public HuesUserStorageProvider create(KeycloakSession session, ComponentModel model) {
        logger.debug("Creating new instance of HuesUserStorageProvider");
        return new HuesUserStorageProvider(session, model);
    }

    @Override
    public void close() {
        logger.debug("Closing HuesUserStorageProviderFactory");
    }
}
