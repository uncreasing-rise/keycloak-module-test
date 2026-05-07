package org.example.entityfederation;

import org.keycloak.component.ComponentModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.storage.StorageId;
import org.keycloak.storage.adapter.AbstractUserAdapterFederatedStorage;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

public class CustomUserAdapter extends AbstractUserAdapterFederatedStorage {

    private final CustomUserEntity entity;
    private final ComponentModel storageModel;
    private static final Map<String, Field> FIELD_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> SHARED_ATTRIBUTES = Set.of("department");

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
        // External user status cannot be changed
    }

    @Override
    public boolean isEmailVerified() {
        return true;
    }

    @Override
    public void setEmailVerified(boolean verified) {
        // External user email verification cannot be changed
    }

    @Override
    public Long getCreatedTimestamp() {
        return System.currentTimeMillis();
    }

    @Override
    public void setCreatedTimestamp(Long timestamp) {
        // External user creation timestamp cannot be changed
    }

    private Field getEntityField(String fieldName) {
        if (!SHARED_ATTRIBUTES.contains(fieldName)) {
            return null;
        }

        return FIELD_CACHE.computeIfAbsent(fieldName, name -> {
            try {
                Field f = CustomUserEntity.class.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) {
                return null;
            }
        });
    }

    private String getExplicitFieldValue(Field field) {
        if (field == null) return null;
        try {
            Object value = field.get(entity);
            return value != null ? value.toString() : null;
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    private void setExplicitFieldValue(Field field, String value) {
        if (field == null) return;
        try {
            field.set(entity, value);
        } catch (IllegalAccessException ignored) {
        }
    }

    @Override
    public String getFirstAttribute(String name) {
        Field field = getEntityField(name);
        if (field != null) {
            return getExplicitFieldValue(field);
        }

        return super.getFirstAttribute(name);
    }

    @Override
    public Stream<String> getAttributeStream(String name) {
        Field field = getEntityField(name);
        if (field != null) {
            String val = getExplicitFieldValue(field);
            return val != null ? Stream.of(val) : Stream.empty();
        }

        return super.getAttributeStream(name);
    }

    @Override
    public Map<String, List<String>> getAttributes() {
        Map<String, List<String>> all = new HashMap<>(super.getAttributes());

        for (String fieldName : SHARED_ATTRIBUTES) {
            Field field = getEntityField(fieldName);
            String val = getExplicitFieldValue(field);
            if (val != null) {
                all.put(fieldName, List.of(val));
            }
        }

        return all;
    }

    @Override
    public void setSingleAttribute(String name, String value) {
        Field field = getEntityField(name);
        if (field != null) {
            setExplicitFieldValue(field, value);
            return;
        }
        super.setSingleAttribute(name, value);
    }

    @Override
    public void removeAttribute(String name) {
        Field field = getEntityField(name);
        if (field != null) {
            setExplicitFieldValue(field, null);
            return;
        }
        
        super.removeAttribute(name);
    }
}
