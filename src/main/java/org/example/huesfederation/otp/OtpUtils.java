package org.example.huesfederation.otp;

import org.keycloak.sessions.AuthenticationSessionModel;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Stateless utility methods shared by OTP authenticator components.
 *
 * <p>Extracted from {@link PhoneOtpAuthenticator} so that inner types such as
 * {@code OtpSessionState} can call them without coupling to the outer class
 * (previously those calls relied on implicit outer-class static access, which
 * is allowed by the JLS but obscures the dependency).
 */
public final class OtpUtils {

    private OtpUtils() {
    }

    // -------------------------------------------------------------------------
    // String helpers
    // -------------------------------------------------------------------------

    public static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    public static int parseIntNote(AuthenticationSessionModel session, String key, int fallback) {
        String raw = session.getAuthNote(key);
        if (raw == null) return fallback;
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static long parseCreatedAt(AuthenticationSessionModel session) {
        String raw = session.getAuthNote("PHONE_OTP_CREATED_AT");
        if (raw == null) return 0L;
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    public static String hashOtp(String otp) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(otp.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8));
    }

    public static String maskPhone(String phone) {
        if (phone == null || phone.length() < 4) return "****";
        return "****" + phone.substring(phone.length() - 4);
    }
}