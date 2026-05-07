package org.example.entityfederation;

import jakarta.persistence.EntityManager;

import org.keycloak.component.ComponentModel;
import org.keycloak.connections.jpa.JpaConnectionProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.storage.UserStorageProviderFactory;

public class CustomUserStorageFactory
        implements UserStorageProviderFactory<CustomUserStorageProvider> {

    public static final String PROVIDER_ID = "entity-federation-storage";

    @Override
    public CustomUserStorageProvider create(
            KeycloakSession session,
            ComponentModel model) {

        EntityManager em =
                session.getProvider(JpaConnectionProvider.class)
                        .getEntityManager();

        return new CustomUserStorageProvider(session, model, em);
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }
}
