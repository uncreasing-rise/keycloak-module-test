package org.example.huesfederation.vneid;

import org.keycloak.broker.oidc.OIDCIdentityProviderConfig;
import org.keycloak.models.IdentityProviderModel;

/**
 * Configuration model for {@link VNeIDIdentityProvider}.
 *
 * <p>Values are stored in Keycloak's {@code identity_provider_config} table
 * via the parent {@link OIDCIdentityProviderConfig} map. Password fields are
 * encrypted at rest by Keycloak when the corresponding
 * {@link org.keycloak.provider.ProviderConfigProperty} is declared with
 * {@code secret = true} in the factory.
 *
 * <h2>mTLS</h2>
 * mTLS is considered enabled when {@link #getMtlsKeystorePath()} returns a
 * non-blank value. All three mTLS fields must be present for the SSL context
 * to be built successfully.
 *
 * <h2>JWE</h2>
 * {@link #getJweDecryptionKeyAlias()} is optional. When present, the named
 * realm key is used for decryption; when absent, the realm's active RSA key
 * is used as a fallback.
 */
public class VNeIDIdentityProviderConfig extends OIDCIdentityProviderConfig {

    // Config map keys — kept as constants to avoid typo-prone string literals.
    static final String KEY_MTLS_KEYSTORE_PATH      = "mtlsKeystorePath";
    static final String KEY_MTLS_KEYSTORE_PASSWORD   = "mtlsKeystorePassword";
    static final String KEY_MTLS_PRIVATE_KEY_PASSWORD = "mtlsPrivateKeyPassword";
    static final String KEY_JWE_DECRYPTION_KEY_ALIAS  = "jweDecryptionKeyAlias";

    public VNeIDIdentityProviderConfig(IdentityProviderModel model) {
        super(model);
    }

    public VNeIDIdentityProviderConfig() {
        super();
    }

    // -------------------------------------------------------------------------
    // mTLS accessors
    // -------------------------------------------------------------------------

    /**
     * Returns the filesystem path to the PKCS#12 keystore holding the VNeID
     * client certificate, or {@code null} if not configured.
     *
     * <p><strong>Deployment note:</strong> this path must exist and be
     * identical on every cluster node. Prefer a shared volume or Kubernetes
     * secret mount over a local path.
     */
    public String getMtlsKeystorePath() {
        return getConfig().get(KEY_MTLS_KEYSTORE_PATH);
    }

    /**
     * Returns the keystore password as a {@code char[]} so callers can
     * zero it out immediately after use, minimising the heap exposure window.
     *
     * @return password characters, or an empty array if not configured
     */
    public char[] getMtlsKeystorePassword() {
        String value = getConfig().get(KEY_MTLS_KEYSTORE_PASSWORD);
        return value != null ? value.toCharArray() : new char[0];
    }

    /**
     * Returns the private-key password as a {@code char[]} for the same
     * reason as {@link #getMtlsKeystorePassword()}.
     *
     * @return password characters, or an empty array if not configured
     */
    public char[] getMtlsPrivateKeyPassword() {
        String value = getConfig().get(KEY_MTLS_PRIVATE_KEY_PASSWORD);
        return value != null ? value.toCharArray() : new char[0];
    }

    /**
     * Convenience predicate — mTLS is enabled when a keystore path is present.
     */
    public boolean isMtlsEnabled() {
        String path = getMtlsKeystorePath();
        return path != null && !path.isBlank();
    }

    // -------------------------------------------------------------------------
    // JWE accessors
    // -------------------------------------------------------------------------

    /**
     * Returns the alias of the realm key to use for JWE decryption, or
     * {@code null} when not configured (fallback: realm's active RSA key).
     */
    public String getJweDecryptionKeyAlias() {
        return getConfig().get(KEY_JWE_DECRYPTION_KEY_ALIAS);
    }
}