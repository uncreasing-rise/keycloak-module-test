package org.example.huesfederation.vneid;

import org.keycloak.broker.provider.AbstractIdentityProviderFactory;
import org.keycloak.models.IdentityProviderModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.provider.ProviderConfigurationBuilder;

import java.util.List;

/**
 * Registers {@link VNeIDIdentityProvider} as a Keycloak identity-provider SPI.
 *
 * <p>The factory is discovered via
 * {@code META-INF/services/org.keycloak.broker.provider.IdentityProviderFactory}.
 */
public class VNeIDIdentityProviderFactory
        extends AbstractIdentityProviderFactory<VNeIDIdentityProvider> {

    public static final String PROVIDER_ID = "vneid-oidc";

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getName() {
        return "VNeID SSO (Hue-S)";
    }

    // -------------------------------------------------------------------------
    // Factory contract
    // -------------------------------------------------------------------------

    @Override
    public VNeIDIdentityProvider create(KeycloakSession session, IdentityProviderModel model) {
        return new VNeIDIdentityProvider(session, new VNeIDIdentityProviderConfig(model));
    }

    @Override
    public VNeIDIdentityProviderConfig createConfig() {
        return new VNeIDIdentityProviderConfig();
    }

    // -------------------------------------------------------------------------
    // Admin UI configuration properties
    // -------------------------------------------------------------------------

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return ProviderConfigurationBuilder.create()

                // -- mTLS: client certificate ----------------------------------

                .property()
                .name(VNeIDIdentityProviderConfig.KEY_MTLS_KEYSTORE_PATH)
                .label("mTLS Keystore Path")
                .helpText(
                        "Absolute filesystem path to the PKCS#12 (.p12) file containing " +
                                "the VNeID client certificate. " +
                                "In clustered or containerised deployments this path must be " +
                                "identical on every node (e.g. via a shared volume or secret mount). " +
                                "Leave blank to disable mTLS."
                )
                .type(ProviderConfigProperty.STRING_TYPE)
                .add()

                .property()
                .name(VNeIDIdentityProviderConfig.KEY_MTLS_KEYSTORE_PASSWORD)
                .label("mTLS Keystore Password")
                .helpText("Password protecting the keystore file. Stored encrypted.")
                .type(ProviderConfigProperty.PASSWORD)
                .secret(true)   // encrypted in DB; masked in admin UI
                .add()

                .property()
                .name(VNeIDIdentityProviderConfig.KEY_MTLS_PRIVATE_KEY_PASSWORD)
                .label("mTLS Private Key Password")
                .helpText(
                        "Password for the private key entry inside the keystore. " +
                                "Often identical to the keystore password. Stored encrypted."
                )
                .type(ProviderConfigProperty.PASSWORD)
                .secret(true)   // encrypted in DB; masked in admin UI
                .add()

                // -- JWE decryption --------------------------------------------

                .property()
                .name(VNeIDIdentityProviderConfig.KEY_JWE_DECRYPTION_KEY_ALIAS)
                .label("JWE Decryption Key Alias")
                .helpText(
                        "Alias of the realm RSA key used to decrypt JWE-encrypted " +
                                "VNeID token responses. " +
                                "Leave blank to use the realm's current active RSA key."
                )
                .type(ProviderConfigProperty.STRING_TYPE)
                .add()

                .build();
    }
}