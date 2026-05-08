package org.example.huesfederation.jpa;

import org.example.huesfederation.jpa.entities.HuesUserAddressEntity;
import org.example.huesfederation.jpa.entities.HuesUserEntity;
import org.keycloak.connections.jpa.entityprovider.JpaEntityProvider;

import java.util.List;

/**
 * Entity Provider for Hues Federation.
 * Informs Keycloak about custom JPA entities.
 */
public class HuesJpaEntityProvider implements JpaEntityProvider {

    private static final List<Class<?>> ENTITIES = List.of(
            HuesUserEntity.class, 
            HuesUserAddressEntity.class
    );

    @Override
    public List<Class<?>> getEntities() {
        return ENTITIES;
    }

    @Override
    public String getChangelogLocation() {
        return "META-INF/jpa-changelog-custom.xml";
    }

    @Override
    public String getFactoryId() {
        return HuesJpaEntityProviderFactory.PROVIDER_ID;
    }

    @Override
    public void close() {
        // No resources to release
    }
}
