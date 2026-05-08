package org.example.huesfederation.vneid;

import java.util.regex.Pattern;

/**
 * Stateless utility methods for handling Vietnamese CCCD (citizen ID) values.
 *
 * <p>Centralised here so validation logic and PII-masking rules are consistent
 * across every class that deals with citizen identifiers.
 */
public final class CccdUtils {

    /** Exactly 12 decimal digits — the only valid CCCD format since 2021. */
    private static final Pattern CCCD_PATTERN = Pattern.compile("^\\d{12}$");

    private CccdUtils() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Returns {@code true} iff {@code cccd} is a non-null, 12-digit string.
     */
    public static boolean isValid(String cccd) {
        return cccd != null && CCCD_PATTERN.matcher(cccd).matches();
    }

    /**
     * Masks all but the last four digits for safe log output.
     *
     * <p>Example: {@code "001234567890"} → {@code "********7890"}.
     *
     * @param cccd raw CCCD value (may be null or malformed)
     * @return masked representation, never null
     */
    public static String mask(String cccd) {
        if (cccd == null || cccd.length() < 4) {
            return "****";
        }
        return "********" + cccd.substring(cccd.length() - 4);
    }
}