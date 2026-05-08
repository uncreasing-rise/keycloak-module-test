package org.example.federation;

import org.jboss.logging.Logger;
import org.mindrot.jbcrypt.BCrypt;

import java.util.List;

public class ExternalUserRepository {
    private static final Logger logger = Logger.getLogger(ExternalUserRepository.class);
    private static final String DEFAULT_USERNAME = "devtest";
    private static final String DEFAULT_EMAIL = "dev@test.com";

    private final List<ExternalUser> users = loadUsers();

    public ExternalUser findByUsername(String username) {
        if (username == null || username.isBlank()) return null;
        return users.stream().filter(u -> u.getUsername().equalsIgnoreCase(username)).findFirst().orElse(null);
    }

    public ExternalUser findByEmail(String email) {
        if (email == null || email.isBlank()) return null;
        return users.stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst().orElse(null);
    }

    public boolean verifyPassword(String username, String password) {
        if (password == null) return false;
        ExternalUser user = findByUsername(username);
        if (user == null) return false;
        try {
            return BCrypt.checkpw(password, user.getPasswordHash());
        } catch (IllegalArgumentException e) {
            logger.warn("Invalid password hash configuration for external user", e);
            return false;
        }
    }

    private List<ExternalUser> loadUsers() {
        String hash = getenvOrProperty("EXTERNAL_USER_PASSWORD_HASH", null);
        if (hash == null || hash.isBlank()) {
            logger.warn("EXTERNAL_USER_PASSWORD_HASH is not configured; static external user is disabled");
            return List.of();
        }

        String username = getenvOrProperty("EXTERNAL_USER_USERNAME", DEFAULT_USERNAME);
        String email = getenvOrProperty("EXTERNAL_USER_EMAIL", DEFAULT_EMAIL);
        return List.of(new ExternalUser(username, email, hash));
    }

    private static String getenvOrProperty(String key, String defaultVal) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) value = System.getenv(key);
        return (value == null || value.isBlank()) ? defaultVal : value;
    }
}
