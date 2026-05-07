package org.example.federation;

import org.keycloak.component.ComponentModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.storage.ReadOnlyException;
import org.keycloak.storage.adapter.AbstractUserAdapterFederatedStorage;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class UserAdapter extends AbstractUserAdapterFederatedStorage {
    private final String externalUsername;
    private final String externalEmail;

    public UserAdapter(KeycloakSession session, RealmModel realm, ComponentModel model, String username, String email) {
        super(session, realm, model);
        this.externalUsername = username;
        this.externalEmail = email;
    }

    @Override
    public String getUsername() {
        return externalUsername;
    }

    @Override
    public void setUsername(String username) {
        throw new ReadOnlyException("Username is read-only for external users");
    }

    @Override
    public String getEmail() {
        return externalEmail;
    }

    @Override
    public String getFirstName() {
        return externalUsername;
    }

    @Override
    public String getLastName() {
        return "External";
    }

    @Override
    public String getFirstAttribute(String name) {
        if (name == null) return null;
        switch (name) {
            case UserModel.USERNAME:
                return getUsername();
            case UserModel.EMAIL:
                return getEmail();
            case UserModel.FIRST_NAME:
                return getFirstName();
            case UserModel.LAST_NAME:
                return getLastName();
            default:
                return null;
        }
    }

    @Override
    public Stream<String> getAttributeStream(String name) {
        String value = getFirstAttribute(name);
        return value == null ? Stream.empty() : Stream.of(value);
    }

    @Override
    public Map<String, List<String>> getAttributes() {
        return Stream.of(
                        Map.entry(UserModel.USERNAME, List.of(getUsername())),
                        Map.entry(UserModel.EMAIL, List.of(getEmail())),
                        Map.entry(UserModel.FIRST_NAME, List.of(getFirstName())),
                        Map.entry(UserModel.LAST_NAME, List.of(getLastName()))
                )
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    @Override
    public Stream<String> getRequiredActionsStream() {
        return Stream.empty();
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public boolean isEmailVerified() {
        return true;
    }

    @Override
    public void addRequiredAction(String action) {}

    @Override
    public void addRequiredAction(UserModel.RequiredAction action) {}
}
