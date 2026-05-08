package org.example.huesfederation.vneid;

import org.jboss.logging.Logger;
import org.keycloak.broker.oidc.OIDCIdentityProvider;
import org.keycloak.broker.provider.BrokeredIdentityContext;
import org.keycloak.broker.provider.IdentityBrokerException;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeyManager;
import org.keycloak.jose.jwe.JWE;
import org.keycloak.jose.jwe.JWEException;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * VNeID-specific OIDC identity provider.
 *
 * <p>Extends the standard Keycloak {@link OIDCIdentityProvider} to handle:
 * <ul>
 *   <li>Optional JWE-encrypted token responses from the VNeID authorization server.</li>
 *   <li>Extraction of the citizen CCCD and identity level from VNeID-specific claims.</li>
 *   <li>mTLS client-certificate configuration for outbound VNeID API calls.</li>
 * </ul>
 *
 * <h2>VNeID claim mapping</h2>
 * <pre>
 *   idc          → VNEID_CCCD   (12-digit citizen ID number)
 *   vneid_level  → VNEID_LEVEL  (identity assurance level: 1 or 2)
 * </pre>
 * Verify claim names against the VNeID OIDC specification before deploying.
 */
public class VNeIDIdentityProvider extends OIDCIdentityProvider {

    private static final Logger LOG = Logger.getLogger(VNeIDIdentityProvider.class);

    /** Auth-session / user-attribute key for the citizen's CCCD number. */
    public static final String VNEID_CCCD  = "VNEID_CCCD";

    /** Auth-session / user-attribute key for the VNeID identity assurance level. */
    public static final String VNEID_LEVEL = "VNEID_LEVEL";

    /**
     * VNeID claim carrying the citizen's 12-digit ID number.
     * Adjust to match the actual claim name in the VNeID OIDC specification.
     */
    private static final String CLAIM_IDC         = "idc";

    /**
     * VNeID claim carrying the identity assurance level.
     * Adjust to match the actual claim name in the VNeID OIDC specification.
     */
    private static final String CLAIM_VNEID_LEVEL = "vneid_level";

    /** A JWE compact serialization always contains exactly 5 Base64url segments. */
    private static final int JWE_SEGMENT_COUNT = 5;

    public VNeIDIdentityProvider(KeycloakSession session, VNeIDIdentityProviderConfig config) {
        super(session, config);
    }

    @Override
    public VNeIDIdentityProviderConfig getConfig() {
        return (VNeIDIdentityProviderConfig) super.getConfig();
    }

    // -------------------------------------------------------------------------
    // Core identity extraction
    // -------------------------------------------------------------------------

    @Override
    public BrokeredIdentityContext getFederatedIdentity(String response) {
        LOG.debug("Processing federated identity from VNeID.");

        String payload = isJwe(response) ? decryptJwe(response) : response;

        try {
            BrokeredIdentityContext context = super.getFederatedIdentity(payload);
            mapVNeIDClaims(context);
            return context;
        } catch (RuntimeException e) {
            LOG.error("Failed to parse VNeID identity payload.", e);
            throw new IdentityBrokerException("Security handshake with VNeID failed.", e);
        }
    }

    /**
     * Extracts VNeID-specific claims from the brokered context and stores them
     * as user attributes for downstream authenticators.
     *
     * @param context the brokered identity context populated by the OIDC parent
     * @throws IdentityBrokerException if the mandatory CCCD claim is absent
     */
    private void mapVNeIDClaims(BrokeredIdentityContext context) {
        // CCCD — mandatory: without it, account linking is impossible.
        String cccd = (String) context.getContextData().get(CLAIM_IDC);
        if (cccd == null || cccd.isBlank()) {
            throw new IdentityBrokerException(
                    "VNeID token is missing the mandatory '" + CLAIM_IDC + "' claim.");
        }
        context.setUserAttribute(VNEID_CCCD, cccd.trim());

        // Identity assurance level — optional.
        Object level = context.getContextData().get(CLAIM_VNEID_LEVEL);
        if (level != null) {
            context.setUserAttribute(VNEID_LEVEL, level.toString());
        } else {
            LOG.debugf("VNeID token does not contain claim '%s' — VNEID_LEVEL not set.", CLAIM_VNEID_LEVEL);
        }
    }

    // -------------------------------------------------------------------------
    // JWE decryption
    // -------------------------------------------------------------------------

    /**
     * Returns {@code true} when {@code response} looks like a JWE compact
     * serialization (exactly {@value #JWE_SEGMENT_COUNT} dot-separated segments).
     */
    private boolean isJwe(String response) {
        return response != null
                && response.split("\\.", -1).length == JWE_SEGMENT_COUNT;
    }

    /**
     * Decrypts a JWE-encrypted VNeID token response using the realm's active
     * RSA private key.
     *
     * @param jweString JWE compact serialization
     * @return plaintext JSON payload as a UTF-8 string
     * @throws IdentityBrokerException on decryption failure
     */
    private String decryptJwe(String jweString) {
        LOG.debug("Decrypting VNeID JWE payload.");
        try {
            KeyManager.ActiveRsaKey activeKey =
                    session.keys().getActiveRsaKey(session.getContext().getRealm());

            PrivateKey privateKey = activeKey.getPrivateKey();

            JWE jwe = new JWE();
            jwe.getKeyStorage().setDecryptionKey(privateKey);
            jwe.verifyAndDecodeJwe(jweString);

            // Explicit UTF-8 — never rely on JVM default charset for JSON payloads.
            String decryptedPayload = new String(jwe.getContent(), StandardCharsets.UTF_8);
            LOG.debug("VNeID JWE payload decrypted successfully.");
            return decryptedPayload;

        } catch (JWEException e) {
            LOG.error("JWE decryption failed — invalid key or unsupported algorithm.", e);
            throw new IdentityBrokerException(
                    "Security handshake with VNeID failed: JWE decryption error.", e);
        } catch (Exception e) {
            LOG.error("Unexpected error during VNeID JWE decryption.", e);
            throw new IdentityBrokerException(
                    "Failed to decrypt VNeID identity payload.", e);
        }
    }

    // -------------------------------------------------------------------------
    // mTLS support
    // -------------------------------------------------------------------------

    /**
     * Builds an {@link SSLContext} configured with the client certificate
     * declared in {@link VNeIDIdentityProviderConfig} for mTLS outbound calls.
     *
     * <p>Password arrays are zeroed immediately after use to minimise the
     * window during which plaintext credentials reside in the heap.
     *
     * @return a configured {@link SSLContext}, or {@code null} if no keystore
     *         path is configured (mTLS disabled)
     * @throws Exception if keystore loading or SSL context initialisation fails
     */
    SSLContext createMtlsSslContext() throws Exception {
        String keystorePath = getConfig().getMtlsKeystorePath();
        if (keystorePath == null || keystorePath.isBlank()) {
            LOG.debug("No mTLS keystore configured — skipping client certificate setup.");
            return null;
        }

        char[] storePassword = getConfig().getMtlsKeystorePassword();
        char[] keyPassword   = getConfig().getMtlsPrivateKeyPassword();

        try {
            KeyStore ks = KeyStore.getInstance("PKCS12");
            try (FileInputStream fis = new FileInputStream(keystorePath)) {
                ks.load(fis, storePassword);
            }

            KeyManagerFactory kmf =
                    KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(ks, keyPassword);

            SSLContext sslContext = SSLContext.getInstance("TLSv1.3");
            sslContext.init(kmf.getKeyManagers(), null, new SecureRandom());

            LOG.debugf("mTLS SSLContext initialised from keystore '%s'.", keystorePath);
            return sslContext;

        } finally {
            // Zero-out credentials immediately — do not leave plaintext in heap.
            Arrays.fill(storePassword, '\0');
            Arrays.fill(keyPassword,   '\0');
        }
    }
}