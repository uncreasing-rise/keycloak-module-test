package org.example.entityfederation;

import org.keycloak.common.util.MultivaluedHashMap;
import org.keycloak.component.ComponentModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.storage.StorageId;
import org.keycloak.storage.adapter.AbstractUserAdapterFederatedStorage;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Optimized User Adapter for Entity Federation.
 * Replaces reflection with direct entity access for better performance and safety.
 */
public class CustomUserAdapter extends AbstractUserAdapterFederatedStorage {

    public static final String ATTR_DEPARTMENT = "department";

    private final CustomUserEntity entity;
    private final ComponentModel storageModel;

    public CustomUserAdapter(
            KeycloakSession session,
            RealmModel realm,
            ComponentModel model,
            CustomUserEntity entity) {

        super(session, realm, model);
        this.entity = entity;
        this.storageModel = model;
    }

    @Override
    public String getId() {
        return StorageId.keycloakId(storageModel, entity.getId());
    }

    @Override
    public String getUsername() { 
        return entity.getUsername(); 
    }

    @Override
    public void setUsername(String username) { 
        entity.setUsername(username);
    }

    @Override
    public String getEmail() { 
        return entity.getEmail(); 
    }

    @Override
    public void setEmail(String email) { 
        entity.setEmail(email);
    }

    @Override
    public String getFirstName() {
        return entity.getFirstName();
    }

    @Override
    public void setFirstName(String firstName) {
        entity.setFirstName(firstName);
    }

    @Override
    public String getLastName() {
        return entity.getLastName();
    }

    @Override
    public void setLastName(String lastName) {
        entity.setLastName(lastName);
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public void setEnabled(boolean enabled) {
        // Operation not supported by this adapter
    }

    @Override
    public boolean isEmailVerified() {
        return true;
    }

    @Override
    public void setEmailVerified(boolean verified) {
        // No-op for this implementation
    }

    @Override
    public Long getCreatedTimestamp() {
        // Return current time as a fallback when created timestamp is not persisted
        return System.currentTimeMillis();
    }

    @Override
    public String getFirstAttribute(String name) {
        if (ATTR_DEPARTMENT.equals(name)) {
            return entity.getDepartment();
        }
        return super.getFirstAttribute(name);
    }

    @Override
    public Stream<String> getAttributeStream(String name) {
        String val = getFirstAttribute(name);
        return val != null ? Stream.of(val) : super.getAttributeStream(name);
    }

    @Override
    public Map<String, List<String>> getAttributes() {
        MultivaluedHashMap<String, String> attrs = new MultivaluedHashMap<>();
        attrs.putAll(super.getAttributes());

        // Populate attributes with core fields for token/profile exposure
        putIfNotNull(attrs, UserModel.USERNAME, entity.getUsername());
        putIfNotNull(attrs, UserModel.EMAIL, entity.getEmail());
        putIfNotNull(attrs, UserModel.FIRST_NAME, entity.getFirstName());
        putIfNotNull(attrs, UserModel.LAST_NAME, entity.getLastName());
        putIfNotNull(attrs, ATTR_DEPARTMENT, entity.getDepartment());

        return attrs;
    }

    @Override
    public void setSingleAttribute(String name, String value) {
        if (ATTR_DEPARTMENT.equals(name)) {
            entity.setDepartment(value);
        } else {
            super.setSingleAttribute(name, value);
        }
    }

    @Override
    public void removeAttribute(String name) {
        if (ATTR_DEPARTMENT.equals(name)) {
            entity.setDepartment(null);
        } else {
            super.removeAttribute(name);
        }
    }

    private void putIfNotNull(MultivaluedHashMap<String, String> attrs, String key, String val) {
        if (val != null && !val.isBlank()) {
            attrs.putSingle(key, val);
        }
    }
}
