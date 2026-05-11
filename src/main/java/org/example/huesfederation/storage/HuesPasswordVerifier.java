package org.example.huesfederation.storage;

import org.jboss.logging.Logger;
import org.mindrot.jbcrypt.BCrypt;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

public final class HuesPasswordVerifier {

    private static final Logger logger = Logger.getLogger(HuesPasswordVerifier.class);
    private static final String PBKDF2_PREFIX = "pbkdf2_sha256";

    private HuesPasswordVerifier() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static boolean verify(String password, String storedHash) {
        if (password == null || storedHash == null || storedHash.isBlank()) {
            return false;
        }

        if (storedHash.startsWith(PBKDF2_PREFIX + "$")) {
            return verifyPbkdf2Sha256(password, storedHash);
        }

        if (storedHash.startsWith("$2a$") || storedHash.startsWith("$2b$") || storedHash.startsWith("$2y$")) {
            try {
                return BCrypt.checkpw(password, storedHash);
            } catch (IllegalArgumentException e) {
                logger.warn("Invalid BCrypt password hash", e);
                return false;
            }
        }

        logger.warn("Unsupported Hues password hash format");
        return false;
    }

    private static boolean verifyPbkdf2Sha256(String password, String storedHash) {
        String[] parts = storedHash.split("\\$", 4);
        if (parts.length != 4) {
            return false;
        }

        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = pbkdf2Sha256(password, salt, iterations, expected.length * Byte.SIZE);

            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException | InvalidKeySpecException e) {
            logger.warn("Invalid PBKDF2 password hash", e);
            return false;
        }
    }

    private static byte[] pbkdf2Sha256(String password, byte[] salt, int iterations, int keyLength)
            throws InvalidKeySpecException {
        if (iterations <= 0 || keyLength <= 0) {
            return new byte[0];
        }

        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, keyLength);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            try {
                return factory.generateSecret(spec).getEncoded();
            } finally {
                spec.clearPassword();
            }
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 is not available", e);
        }
    }
}
