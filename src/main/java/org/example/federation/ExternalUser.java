package org.example.federation;

public class ExternalUser {
    public String username;
    public String email;
    public String password;

    public ExternalUser(String username, String email, String password) {
        this.username = username;
        this.email = email;
        this.password = password;
    }
}