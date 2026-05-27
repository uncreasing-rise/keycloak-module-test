package org.example.huesfederation.rest;

import org.keycloak.models.KeycloakSession;
import org.keycloak.services.resource.RealmResourceProvider;

public class HuesResourceProvider implements RealmResourceProvider {

    private final KeycloakSession session;

    public HuesResourceProvider(KeycloakSession session) {
        this.session = session;
    }

    @Override
    public Object getResource() {
        return new HuesResource(session);
    }

    @Override
    public void close() {
    }
}
