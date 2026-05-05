package org.example.federation;

import java.util.List;

public class ExternalUserRepository {
    private List<ExternalUser> users = List.of(
            new ExternalUser("devtest", "dev@test.com", "password123")
    );

    public ExternalUser findByUsername(String username) {
        return users.stream().filter(u -> u.username.equalsIgnoreCase(username)).findFirst().orElse(null);
    }

    public ExternalUser findByEmail(String email) {
        return users.stream().filter(u -> u.email.equalsIgnoreCase(email)).findFirst().orElse(null);
    }

    public boolean verifyPassword(String username, String password) {
        ExternalUser user = findByUsername(username);
        return user != null && user.password.equals(password);
    }
}