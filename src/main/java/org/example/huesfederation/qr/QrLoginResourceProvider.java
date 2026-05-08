package org.example.huesfederation.qr;

import org.keycloak.models.KeycloakSession;
import org.keycloak.services.resource.RealmResourceProvider;

public class QrLoginResourceProvider implements RealmResourceProvider {

    private final KeycloakSession session;

    public QrLoginResourceProvider(KeycloakSession session) {
        this.session = session;
    }

    /**
     * Returns a new QrLoginResource instance per request.
     * Must NOT be cached/singleton because QrLoginResource holds a
     * request-scoped KeycloakSession.
     */
    @Override
    public Object getResource() {
        return new QrLoginResource(session);
    }

    @Override
    public void close() {
        // Session lifecycle is managed by Keycloak – nothing to release here.
    }
}