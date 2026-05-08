package org.example.entityfederation;

import org.keycloak.connections.jpa.entityprovider.JpaEntityProvider;

import java.util.List;

public class CustomJpaEntityProvider implements JpaEntityProvider {

    @Override
    public List<Class<?>> getEntities() {
        return List.of(CustomUserEntity.class);
    }

    @Override
    public String getChangelogLocation() {
        return "META-INF/jpa-changelog-custom.xml";
    }

    @Override
    public void close() {
    }

    @Override
    public String getFactoryId() {
        return CustomJpaEntityProviderFactory.ID;
    }
}
