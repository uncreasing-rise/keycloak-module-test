package org.example.huesfederation.factory;

import org.example.huesfederation.provider.HuesJpaEntityProvider;
import org.keycloak.Config;
import org.keycloak.connections.jpa.entityprovider.JpaEntityProvider;
import org.keycloak.connections.jpa.entityprovider.JpaEntityProviderFactory;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;

public class HuesJpaEntityProviderFactory implements JpaEntityProviderFactory {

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
    public void init(Config.Scope config) {}

    @Override
    public void postInit(KeycloakSessionFactory factory) {}

    @Override
    public void close() {}
}