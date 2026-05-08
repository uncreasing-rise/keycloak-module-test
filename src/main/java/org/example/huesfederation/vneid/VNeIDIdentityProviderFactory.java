package org.example.huesfederation.vneid;

import org.keycloak.broker.oidc.OIDCIdentityProviderConfig;
import org.keycloak.broker.provider.AbstractIdentityProviderFactory;
import org.keycloak.models.IdentityProviderModel;
import org.keycloak.models.KeycloakSession;

/**
 * Phase 1: Factory for VNeID Identity Provider.
 */
public class VNeIDIdentityProviderFactory extends AbstractIdentityProviderFactory<VNeIDIdentityProvider> {

    public static final String PROVIDER_ID = "vneid-oidc";

    @Override
    public String getName() {
        return "VNeID SSO";
    }

    @Override
    public VNeIDIdentityProvider create(KeycloakSession session, IdentityProviderModel model) {
        return new VNeIDIdentityProvider(session, new OIDCIdentityProviderConfig(model));
    }

    @Override
    public OIDCIdentityProviderConfig createConfig() {
        return new OIDCIdentityProviderConfig();
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }
}
