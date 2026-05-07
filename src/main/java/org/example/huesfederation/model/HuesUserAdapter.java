package org.example.huesfederation.model;

import org.example.huesfederation.entity.HuesUserEntity;
import org.keycloak.component.ComponentModel;
import org.keycloak.common.util.MultivaluedHashMap;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.storage.ReadOnlyException;
import org.keycloak.storage.adapter.AbstractUserAdapterFederatedStorage;

import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

public class HuesUserAdapter extends AbstractUserAdapterFederatedStorage {

    private static final String ATTR_PHONE          = "phone";
    private static final String ATTR_AVATAR_URL     = "avatarUrl";
    private static final String ATTR_BIRTHDATE      = "birthDate";
    private static final String ATTR_GENDER         = "gender";
    private static final String ATTR_RELIGION_ID    = "religionId";
    private static final String ATTR_PHONE_VERIFIED = "phoneVerified";
    private static final String ATTR_ENABLE         = "enabled";
    private static final String ATTR_CREATED_AT     = "createdAt";
    private static final String ATTR_UPDATED_AT     = "updatedAt";
    private static final String ATTR_HOME_ADDRESS       = "homeAddress";
    private static final String ATTR_TEMPORARY_ADDRESS  = "temporaryAddress";
    private static final String ATTR_HOMETOWN_ADDRESS   = "hometownAddress";
    private static final String LEGACY_ATTR_ADDRESS_PREFIX = "address_";
    private static final Set<String> MANAGED_DB_ATTRIBUTES = Set.of(
            UserModel.USERNAME,
            UserModel.EMAIL,
            UserModel.FIRST_NAME,
            UserModel.LAST_NAME,
            ATTR_PHONE,
            ATTR_AVATAR_URL,
            ATTR_BIRTHDATE,
            ATTR_GENDER,
            ATTR_RELIGION_ID,
            ATTR_PHONE_VERIFIED,
            ATTR_ENABLE,
            ATTR_CREATED_AT,
            ATTR_UPDATED_AT,
            ATTR_HOME_ADDRESS,
            ATTR_TEMPORARY_ADDRESS,
            ATTR_HOMETOWN_ADDRESS,
            "avatar_url",
            "birthdate",
            "religion_id",
            "phone_verified",
            "enable",
            "created_at",
            "updated_at"
    );

    private final HuesUserEntity entity;

    public HuesUserAdapter(KeycloakSession session, RealmModel realm,
                           ComponentModel model, HuesUserEntity entity) {
        super(session, realm, model);
        this.entity = entity;
    }

    @Override
    public String getUsername() { return entity.getUsername(); }

    @Override
    public void setUsername(String username) {
        throw new ReadOnlyException("Username is read-only");
    }

    @Override
    public String getEmail() { return entity.getEmail(); }

    @Override
    public String getFirstName() { return entity.getName(); }

    @Override
    public String getLastName() { return null; }

    @Override
    public boolean isEnabled() { return entity.isEnabled(); }

    @Override
    public boolean isEmailVerified() {
        Boolean emailVerified = entity.getEmailVerified();
        return emailVerified == null || emailVerified;
    }

    @Override
    public Long getCreatedTimestamp() {
        if (entity.getCreatedAt() != null) {
            return entity.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        }
        if (entity.getUpdatedAt() != null) {
            return entity.getUpdatedAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        }
        Long createdTimestamp = super.getCreatedTimestamp();
        if (createdTimestamp != null) {
            return createdTimestamp;
        }
        return System.currentTimeMillis();
    }

    @Override
    public Map<String, List<String>> getAttributes() {
        Map<String, List<String>> attrs = super.getAttributes();
        MultivaluedHashMap<String, String> allAttrs = new MultivaluedHashMap<>();
        allAttrs.putAll(attrs);
        allAttrs.keySet().removeIf(HuesUserAdapter::isManagedDbAttributeKey);

        // Ghi đè dữ liệu từ Database riêng của mình
        putIfPresent(allAttrs, ATTR_PHONE,           entity.getPhone());
        putIfPresent(allAttrs, ATTR_AVATAR_URL,      entity.getAvatarUrl());

        if (entity.getBirthdate() != null)
            putIfPresent(allAttrs, ATTR_BIRTHDATE, entity.getBirthdate().toString());

        if (entity.getGender() != null)
            putIfPresent(allAttrs, ATTR_GENDER, entity.getGender().toString());

        if (entity.getReligionId() != null)
            putIfPresent(allAttrs, ATTR_RELIGION_ID, entity.getReligionId().toString());

        putIfPresent(allAttrs, ATTR_PHONE_VERIFIED, String.valueOf(Boolean.TRUE.equals(entity.getPhoneVerified())));
        putIfPresent(allAttrs, ATTR_ENABLE, String.valueOf(entity.isEnabled()));

        if (entity.getCreatedAt() != null) {
            putIfPresent(allAttrs, ATTR_CREATED_AT, entity.getCreatedAt().toString());
        }

        if (entity.getUpdatedAt() != null) {
            putIfPresent(allAttrs, ATTR_UPDATED_AT, entity.getUpdatedAt().toString());
        }

        // Xử lý Addresses (Lazy loading thông qua JPA entity)
        if (entity.getAddresses() != null) {
            entity.getAddresses().stream()
                    .filter(Objects::nonNull)
                    .filter(addr -> addr.getAddressType() != null)
                    .forEach(addr -> putAddressAttributes(allAttrs, addr));
        }

        return allAttrs;
    }

    @Override
    public Stream<String> getAttributeStream(String name) {
        Map<String, List<String>> attributes = getAttributes();
        return attributes.containsKey(name) ? attributes.get(name).stream() : Stream.empty();
    }

    @Override
    public String getFirstAttribute(String name) {
        return getAttributeStream(name).findFirst().orElse(null);
    }


    private static boolean isManagedDbAttributeKey(String name) {
        return MANAGED_DB_ATTRIBUTES.contains(name) || name.startsWith(LEGACY_ATTR_ADDRESS_PREFIX);
    }

    private static void putIfPresent(MultivaluedHashMap<String, String> attrs, String key, String value) {
        if (value != null && !value.isBlank()) {
            attrs.putSingle(key, value);
        }
    }

    private static void putAddressAttributes(MultivaluedHashMap<String, String> attrs, org.example.huesfederation.entity.HuesUserAddressEntity addr) {
        Integer t = addr.getAddressType();
        String key = null;
        if (t != null) {
            switch (t) {
                case 1:
                    key = ATTR_HOME_ADDRESS;
                    break;
                case 2:
                    key = ATTR_TEMPORARY_ADDRESS;
                    break;
                case 3:
                    key = ATTR_HOMETOWN_ADDRESS;
                    break;
                default:
                    key = null;
            }
        }
        if (key == null) return;
        putIfPresent(attrs, key, addr.getFullAddress());
    }

}
