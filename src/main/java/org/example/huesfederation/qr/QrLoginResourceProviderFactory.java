package org.example.huesfederation.qr;

import org.keycloak.Config;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.services.resource.RealmResourceProvider;
import org.keycloak.services.resource.RealmResourceProviderFactory;

public class QrLoginResourceProviderFactory implements RealmResourceProviderFactory {

    /**
     * The URL segment under which this REST resource is mounted.
     * Final endpoint will be:
     *   POST /realms/{realm}/qr-login/confirm
     *
     * Note: this value intentionally matches the referenceCategory in
     * QRLoginAuthenticatorFactory ("qr-login"), but they belong to different
     * Keycloak SPI registries and do not conflict.
     */
    public static final String ID = "qr-login";

    /**
     * Creates a new provider per request so that the request-scoped
     * KeycloakSession is never shared across threads.
     */
    @Override
    public RealmResourceProvider create(KeycloakSession session) {
        return new QrLoginResourceProvider(session);
    }

    @Override
    public void init(Config.Scope config) {
        // No static configuration needed.
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
        // No cross-provider wiring needed.
    }

    @Override
    public void close() {
        // No resources to release.
    }

    @Override
    public String getId() {
        return ID;
    }
}