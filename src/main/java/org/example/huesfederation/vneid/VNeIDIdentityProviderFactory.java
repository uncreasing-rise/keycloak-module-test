package org.example.huesfederation.vneid;

import org.keycloak.broker.provider.AbstractIdentityProviderFactory;
import org.keycloak.models.IdentityProviderModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.provider.ProviderConfigurationBuilder;

import java.util.List;

public class VNeIDIdentityProviderFactory
        extends AbstractIdentityProviderFactory<VNeIDIdentityProvider> {

    public static final String PROVIDER_ID = "vneid-oidc";

    @Override
    public String getName() {
        return "VNeID SSO (Hue-S)";
    }

    @Override
    public VNeIDIdentityProvider create(KeycloakSession session, IdentityProviderModel model) {
        return new VNeIDIdentityProvider(session, new VNeIDIdentityProviderConfig(model));
    }

    @Override
    public VNeIDIdentityProviderConfig createConfig() {
        return new VNeIDIdentityProviderConfig();
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return ProviderConfigurationBuilder.create()
                .property().name("mtlsKeystorePath")
                .label("mTLS Keystore Path")
                .helpText("Path to the .p12 or .jks file containing the VNeID client certificate.")
                .type(ProviderConfigProperty.STRING_TYPE)
                .add()
                
                .property().name("mtlsKeystorePassword")
                .label("mTLS Keystore Password")
                .helpText("Password for the keystore.")
                .type(ProviderConfigProperty.PASSWORD)
                .add()

                .property().name("mtlsPrivateKeyPassword")
                .label("mTLS Private Key Password")
                .helpText("Password for the private key inside the keystore.")
                .type(ProviderConfigProperty.PASSWORD)
                .add()

                .property().name("jweDecryptionKeyAlias")
                .label("JWE Decryption Key Alias")
                .helpText("Alias of the private key in the realm keys used to decrypt VNeID JWE payloads.")
                .type(ProviderConfigProperty.STRING_TYPE)
                .add()
                .build();
    }
}
