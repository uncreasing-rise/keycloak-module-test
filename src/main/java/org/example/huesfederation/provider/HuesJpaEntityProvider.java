package org.example.huesfederation.provider;

import org.example.huesfederation.entity.HuesUserEntity;
import org.example.huesfederation.entity.HuesUserAddressEntity;
import org.example.huesfederation.factory.HuesJpaEntityProviderFactory;
import org.keycloak.connections.jpa.entityprovider.JpaEntityProvider;

import java.util.Arrays;
import java.util.List;

public class HuesJpaEntityProvider implements JpaEntityProvider {

    @Override
    public List<Class<?>> getEntities() {
        return Arrays.asList(HuesUserEntity.class, HuesUserAddressEntity.class);
    }

    @Override
    public String getChangelogLocation() {
        return null;
    }

    @Override
    public String getFactoryId() {
        return HuesJpaEntityProviderFactory.PROVIDER_ID;
    }

    @Override
    public void close() {}
}
