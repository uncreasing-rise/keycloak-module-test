package org.example.huesfederation.vneid;

import org.jboss.logging.Logger;
import org.keycloak.broker.oidc.OIDCIdentityProvider;
import org.keycloak.broker.provider.BrokeredIdentityContext;
import org.keycloak.broker.provider.IdentityBrokerException;
import org.keycloak.broker.provider.util.SimpleHttp;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeyManager;
import org.keycloak.jose.jwe.JWE;
import org.keycloak.jose.jwe.JWEException;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.PrivateKey;

public class VNeIDIdentityProvider extends OIDCIdentityProvider {

    private static final Logger logger = Logger.getLogger(VNeIDIdentityProvider.class);

    public static final String VNEID_CCCD = "VNEID_CCCD";
    public static final String VNEID_LEVEL = "VNEID_LEVEL";

    public VNeIDIdentityProvider(KeycloakSession session, VNeIDIdentityProviderConfig config) {
        super(session, config);
    }

    @Override
    public VNeIDIdentityProviderConfig getConfig() {
        return (VNeIDIdentityProviderConfig) super.getConfig();
    }

    @Override
    public BrokeredIdentityContext getFederatedIdentity(String response) {
        logger.debug("Processing federated identity from VNeID");
        
        String decryptedResponse = response;
        if (isJwe(response)) {
            decryptedResponse = decryptJwe(response);
        }

        try {
            BrokeredIdentityContext context = super.getFederatedIdentity(decryptedResponse);

            String cccd = context.getId();
            context.setUserAttribute(VNEID_CCCD, cccd);
            
            Object level = context.getContextData().get("vneid_level");
            if (level != null) {
                context.setUserAttribute(VNEID_LEVEL, level.toString());
            }
            
            return context;
        } catch (RuntimeException e) {
            logger.error("Failed to parse VNeID identity payload", e);
            throw new IdentityBrokerException("Security handshake with VNeID failed", e);
        }
    }

    private boolean isJwe(String response) {
        return response != null && response.split("\\.").length == 5;
    }

    private String decryptJwe(String jweString) {
        logger.debug("Attempting to decrypt VNeID JWE payload");
        try {
            KeyManager.ActiveRsaKey activeKey = session.keys().getActiveRsaKey(session.getContext().getRealm());
            PrivateKey privateKey = activeKey.getPrivateKey();
            
            JWE jwe = new JWE();
            jwe.getKeyStorage().setDecryptionKey(privateKey);
            
            jwe.verifyAndDecodeJwe(jweString);
            
            String decryptedPayload = new String(jwe.getContent());
            logger.debug("Successfully decrypted VNeID JWE payload");
            
            return decryptedPayload;
        } catch (JWEException e) {
            logger.error("JWE decryption failed: invalid key or unsupported algorithm", e);
            throw new IdentityBrokerException("Security handshake with VNeID failed: JWE decryption error", e);
        } catch (Exception e) {
            logger.error("Unexpected error during JWE decryption", e);
            throw new IdentityBrokerException("Failed to decrypt VNeID identity payload", e);
        }
    }

    private SSLContext createMtlsSslContext() throws Exception {
        String keystorePath = getConfig().getMtlsKeystorePath();
        if (keystorePath == null || keystorePath.isBlank()) return null;

        char[] password = getConfig().getMtlsKeystorePassword().toCharArray();
        char[] keyPassword = getConfig().getMtlsPrivateKeyPassword().toCharArray();

        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream(keystorePath)) {
            ks.load(fis, password);
        }

        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, keyPassword);

        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(kmf.getKeyManagers(), null, new SecureRandom());
        
        return sslContext;
    }
}
