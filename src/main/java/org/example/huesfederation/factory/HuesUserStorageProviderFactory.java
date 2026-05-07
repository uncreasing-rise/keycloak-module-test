package org.example.huesfederation.factory;

import org.example.huesfederation.provider.HuesUserStorageProvider;
import org.keycloak.component.ComponentModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.storage.UserStorageProviderFactory;

public class HuesUserStorageProviderFactory
        implements UserStorageProviderFactory<HuesUserStorageProvider> {

    public static final String PROVIDER_ID = "hues-user-federation";

    @Override
    public String getId() { return PROVIDER_ID; }

    @Override
    public HuesUserStorageProvider create(KeycloakSession session, ComponentModel model) {
        return new HuesUserStorageProvider(session, model);
    }
}