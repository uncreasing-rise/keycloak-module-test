package org.example.huesfederation.vneid;

import org.keycloak.broker.oidc.OIDCIdentityProviderConfig;
import org.keycloak.models.IdentityProviderModel;

public class VNeIDIdentityProviderConfig extends OIDCIdentityProviderConfig {

    public VNeIDIdentityProviderConfig(IdentityProviderModel model) {
        super(model);
    }

    public VNeIDIdentityProviderConfig() {
        super();
    }

    public String getMtlsKeystorePath() {
        return getConfig().get("mtlsKeystorePath");
    }

    public String getMtlsKeystorePassword() {
        return getConfig().get("mtlsKeystorePassword");
    }

    public String getMtlsPrivateKeyPassword() {
        return getConfig().get("mtlsPrivateKeyPassword");
    }

    public String getJweDecryptionKeyAlias() {
        return getConfig().get("jweDecryptionKeyAlias");
    }
}
