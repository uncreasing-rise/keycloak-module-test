package org.example.huesfederation.storage.model;

import org.example.huesfederation.jpa.entities.HuesUserAddressEntity;
import org.example.huesfederation.jpa.entities.HuesUserEntity;
import org.example.huesfederation.vneid.VNeIDIdentityProvider;
import org.jboss.logging.Logger;
import org.keycloak.common.util.MultivaluedHashMap;
import org.keycloak.component.ComponentModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.storage.ReadOnlyException;
import org.keycloak.storage.StorageId;
import org.keycloak.storage.adapter.AbstractUserAdapterFederatedStorage;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Stream;

/**
 * Optimized User Adapter for Hues Federation.
 * Implements efficient attribute mapping and address lookup caching.
 */
public class HuesUserAdapter extends AbstractUserAdapterFederatedStorage {

    private static final Logger logger = Logger.getLogger(HuesUserAdapter.class);

    // Attribute keys used for exposing user fields as attributes
    public static final String ATTR_PHONE = "phone";
    public static final String ATTR_AVATAR_URL = "avatarUrl";
    public static final String ATTR_BIRTHDATE = "birthDate";
    public static final String ATTR_GENDER = "gender";
    public static final String ATTR_RELIGION_ID = "religionId";
    public static final String ATTR_PHONE_VERIFIED = "phoneVerified";
    public static final String ATTR_ENABLE = "enabled";
    public static final String ATTR_CREATED_AT = "createdAt";
    public static final String ATTR_UPDATED_AT = "updatedAt";
    
    public static final String ATTR_HOME_ADDRESS = "homeAddress";
    public static final String ATTR_TEMPORARY_ADDRESS = "temporaryAddress";
    public static final String ATTR_HOMETOWN_ADDRESS = "hometownAddress";

    private static final ZoneId SYSTEM_ZONE = ZoneId.systemDefault();

    private final HuesUserEntity entity;
    private final ComponentModel storageModel;
    
    private Map<String, List<String>> cachedAttributes;
    private Map<Integer, HuesUserAddressEntity> addressCache;

    public HuesUserAdapter(KeycloakSession session, RealmModel realm, ComponentModel model, HuesUserEntity entity) {
        super(session, realm, model);
        this.entity = entity;
        this.storageModel = model;
    }

    @Override
    public String getId() {
        return StorageId.keycloakId(storageModel, entity.getUsername());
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
        return entity.getName();
    }

    @Override
    public void setFirstName(String firstName) {
        entity.setName(firstName);
    }

    @Override
    public String getLastName() {
        return ""; // Return empty string to avoid nulls for last name
    }

    @Override
    public void setLastName(String lastName) {
        // Hue-S uses a single 'name' field; ignore last name or prepend to name if needed
    }

    @Override
    public boolean isEnabled() {
        return entity.isEnabled();
    }

    @Override
    public void setEnabled(boolean enabled) {
        entity.setEnabled(enabled);
    }

    @Override
    public void setSingleAttribute(String name, String value) {
        switch (name) {
            case ATTR_PHONE -> entity.setPhone(value);
            case ATTR_AVATAR_URL -> entity.setAvatarUrl(value);
            case ATTR_BIRTHDATE -> entity.setBirthdate(LocalDate.parse(value));
            case ATTR_GENDER -> entity.setGender(Integer.parseInt(value));
            case ATTR_RELIGION_ID -> entity.setReligionId(Integer.parseInt(value));
            case VNeIDIdentityProvider.VNEID_CCCD -> entity.setCitizenId(value);
            default -> super.setSingleAttribute(name, value);
        }
    }

    @Override
    public void setAttribute(String name, List<String> values) {
        if (values != null && !values.isEmpty()) {
            setSingleAttribute(name, values.get(0));
        } else {
            super.setAttribute(name, values);
        }
    }

    @Override
    public boolean isEmailVerified() {
        return !Boolean.FALSE.equals(entity.getEmailVerified());
    }

    @Override
    public Long getCreatedTimestamp() {
        if (entity.getCreatedAt() != null) {
            return entity.getCreatedAt().atZone(SYSTEM_ZONE).toInstant().toEpochMilli();
        }
        return super.getCreatedTimestamp();
    }

    @Override
    public Map<String, List<String>> getAttributes() {
        if (cachedAttributes != null) return cachedAttributes;

        MultivaluedHashMap<String, String> attrs = new MultivaluedHashMap<>();
        attrs.putAll(super.getAttributes());

        // Populate attribute map with primary entity fields
        putIfNotNull(attrs, UserModel.USERNAME, entity.getUsername());
        putIfNotNull(attrs, UserModel.EMAIL, entity.getEmail());
        putIfNotNull(attrs, UserModel.FIRST_NAME, entity.getName());
        putIfNotNull(attrs, ATTR_PHONE, entity.getPhone());
        putIfNotNull(attrs, ATTR_AVATAR_URL, entity.getAvatarUrl());
        putIfNotNull(attrs, ATTR_PHONE_VERIFIED, String.valueOf(Boolean.TRUE.equals(entity.getPhoneVerified())));
        putIfNotNull(attrs, ATTR_ENABLE, String.valueOf(entity.isEnabled()));
        
        if (entity.getBirthdate() != null) putIfNotNull(attrs, ATTR_BIRTHDATE, entity.getBirthdate().toString());
        if (entity.getGender() != null) putIfNotNull(attrs, ATTR_GENDER, entity.getGender().toString());
        if (entity.getReligionId() != null) putIfNotNull(attrs, ATTR_RELIGION_ID, entity.getReligionId().toString());
        if (entity.getCitizenId() != null) putIfNotNull(attrs, VNeIDIdentityProvider.VNEID_CCCD, entity.getCitizenId());
        if (entity.getCreatedAt() != null) {
            putIfNotNull(attrs, ATTR_CREATED_AT, String.valueOf(toEpochMillis(entity.getCreatedAt())));
        }
        if (entity.getUpdatedAt() != null) {
            putIfNotNull(attrs, ATTR_UPDATED_AT, String.valueOf(toEpochMillis(entity.getUpdatedAt())));
        }

        // Include address attributes when present
        if (entity.getAddresses() != null) {
            for (HuesUserAddressEntity addr : entity.getAddresses()) {
                mapAddress(attrs, addr);
            }
        }

        this.cachedAttributes = Collections.unmodifiableMap(attrs);
        return cachedAttributes;
    }

    @Override
    public String getFirstAttribute(String name) {
        return switch (name) {
            case UserModel.USERNAME -> entity.getUsername();
            case UserModel.EMAIL -> entity.getEmail();
            case UserModel.FIRST_NAME -> entity.getName();
            case ATTR_PHONE -> entity.getPhone();
            case ATTR_AVATAR_URL -> entity.getAvatarUrl();
            case ATTR_PHONE_VERIFIED -> String.valueOf(Boolean.TRUE.equals(entity.getPhoneVerified()));
            case ATTR_BIRTHDATE -> Objects.toString(entity.getBirthdate(), null);
            case ATTR_GENDER -> Objects.toString(entity.getGender(), null);
            case ATTR_RELIGION_ID -> Objects.toString(entity.getReligionId(), null);
            case VNeIDIdentityProvider.VNEID_CCCD -> entity.getCitizenId();
            case ATTR_CREATED_AT -> entity.getCreatedAt() == null ? null : String.valueOf(toEpochMillis(entity.getCreatedAt()));
            case ATTR_UPDATED_AT -> entity.getUpdatedAt() == null ? null : String.valueOf(toEpochMillis(entity.getUpdatedAt()));
            case ATTR_HOME_ADDRESS -> getAddressString(1);
            case ATTR_TEMPORARY_ADDRESS -> getAddressString(2);
            case ATTR_HOMETOWN_ADDRESS -> getAddressString(3);
            default -> super.getFirstAttribute(name);
        };
    }

    @Override
    public Stream<String> getAttributeStream(String name) {
        String val = getFirstAttribute(name);
        return val != null ? Stream.of(val) : Stream.empty();
    }

    private void mapAddress(MultivaluedHashMap<String, String> attrs, HuesUserAddressEntity addr) {
        String key = switch (addr.getAddressType()) {
            case 1 -> ATTR_HOME_ADDRESS;
            case 2 -> ATTR_TEMPORARY_ADDRESS;
            case 3 -> ATTR_HOMETOWN_ADDRESS;
            default -> null;
        };

        if (key != null) {
            String full = addr.getFullAddress();
            if (full != null) attrs.putSingle(key, full);
            
            String prefix = switch (addr.getAddressType()) {
                case 1 -> "home_";
                case 2 -> "temp_";
                case 3 -> "hometown_";
                default -> "";
            };
            
            if (!prefix.isEmpty()) {
                putIfNotNull(attrs, prefix + "province_id", Objects.toString(addr.getProvinceId(), null));
                putIfNotNull(attrs, prefix + "ward_id", Objects.toString(addr.getWardId(), null));
                putIfNotNull(attrs, prefix + "address_line", addr.getAddressLine());
            }
        }
    }

    private String getAddressString(int type) {
        ensureAddressCache();
        HuesUserAddressEntity addr = addressCache.get(type);
        return addr != null ? addr.getFullAddress() : null;
    }

    private void ensureAddressCache() {
        if (addressCache == null) {
            addressCache = new HashMap<>();
            if (entity.getAddresses() != null) {
                for (HuesUserAddressEntity addr : entity.getAddresses()) {
                    if (addr.getAddressType() != null) {
                        addressCache.put(addr.getAddressType(), addr);
                    }
                }
            }
        }
    }

    private void putIfNotNull(MultivaluedHashMap<String, String> attrs, String key, String val) {
        if (val != null && !val.isBlank()) {
            attrs.putSingle(key, val);
        }
    }

    private long toEpochMillis(java.time.LocalDateTime value) {
        return value.atZone(SYSTEM_ZONE).toInstant().toEpochMilli();
    }
}
