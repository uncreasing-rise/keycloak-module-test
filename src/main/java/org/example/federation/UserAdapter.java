package org.example.federation;

import org.keycloak.component.ComponentModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.storage.ReadOnlyException;
import org.keycloak.storage.StorageId;
import org.keycloak.storage.adapter.AbstractUserAdapterFederatedStorage;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class UserAdapter extends AbstractUserAdapterFederatedStorage {
    private final String externalUsername;
    private final String externalEmail;
    private final String externalFirstName;
    private final String externalLastName;
    private final boolean enabled;
    private final boolean emailVerified;
    private final long createdTimestamp;
    private final ComponentModel storageModel;

    public UserAdapter(KeycloakSession session, RealmModel realm, ComponentModel model, String username, String email) {
        super(session, realm, model);
        this.storageModel = model;
        this.externalUsername = username;
        this.externalEmail = email;
        this.externalFirstName = username;
        this.externalLastName = "External";
        this.enabled = true;
        this.emailVerified = true;
        this.createdTimestamp = System.currentTimeMillis();
    }

    public UserAdapter(KeycloakSession session, RealmModel realm, ComponentModel model, String username, String email, String firstName, String lastName) {
        super(session, realm, model);
        this.storageModel = model;
        this.externalUsername = username;
        this.externalEmail = email;
        this.externalFirstName = firstName != null ? firstName : username;
        this.externalLastName = lastName != null ? lastName : "External";
        this.enabled = true;
        this.emailVerified = true;
        this.createdTimestamp = System.currentTimeMillis();
    }

    @Override
    public String getId() {
        return StorageId.keycloakId(storageModel, externalUsername);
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
    public void setEmail(String email) {
        throw new ReadOnlyException("Email is read-only for external users");
    }

    @Override
    public String getFirstName() {
        return externalFirstName;
    }

    @Override
    public void setFirstName(String firstName) {
        throw new ReadOnlyException("First name is read-only for external users");
    }

    @Override
    public String getLastName() {
        return externalLastName;
    }

    @Override
    public void setLastName(String lastName) {
        throw new ReadOnlyException("Last name is read-only for external users");
    }

    @Override
    public String getFirstAttribute(String name) {
        if (name == null) return null;
        return switch (name) {
            case UserModel.USERNAME -> getUsername();
            case UserModel.EMAIL -> getEmail();
            case UserModel.FIRST_NAME -> getFirstName();
            case UserModel.LAST_NAME -> getLastName();
            default -> super.getFirstAttribute(name);
        };
    }

    @Override
    public Stream<String> getAttributeStream(String name) {
        String value = getFirstAttribute(name);
        return value == null ? super.getAttributeStream(name) : Stream.of(value);
    }

    @Override
    public Map<String, List<String>> getAttributes() {
        org.keycloak.common.util.MultivaluedHashMap<String, String> attrs = new org.keycloak.common.util.MultivaluedHashMap<>();
        attrs.putAll(super.getAttributes());

        putIfNotNull(attrs, UserModel.USERNAME, getUsername());
        putIfNotNull(attrs, UserModel.EMAIL, getEmail());
        putIfNotNull(attrs, UserModel.FIRST_NAME, getFirstName());
        putIfNotNull(attrs, UserModel.LAST_NAME, getLastName());

        return attrs;
    }

    private void putIfNotNull(org.keycloak.common.util.MultivaluedHashMap<String, String> attrs, String key, String val) {
        if (val != null && !val.isBlank()) {
            attrs.putSingle(key, val);
        }
    }

    @Override
    public Stream<String> getRequiredActionsStream() {
        return Stream.empty();
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public void setEnabled(boolean enabled) {
        throw new ReadOnlyException("Enabled status is read-only for external users");
    }

    @Override
    public boolean isEmailVerified() {
        return emailVerified;
    }

    @Override
    public void setEmailVerified(boolean verified) {
        throw new ReadOnlyException("Email verification status is read-only for external users");
    }

    @Override
    public Long getCreatedTimestamp() {
        return createdTimestamp;
    }

    @Override
    public void setCreatedTimestamp(Long timestamp) {
        throw new ReadOnlyException("Creation timestamp is read-only for external users");
    }

    @Override
    public void addRequiredAction(String action) {}

    @Override
    public void addRequiredAction(UserModel.RequiredAction action) {}
}
