package org.example.huesfederation.model;

import org.example.huesfederation.entity.HuesUserAddressEntity;
import org.example.huesfederation.entity.HuesUserEntity;
import org.keycloak.component.ComponentModel;
import org.keycloak.common.util.MultivaluedHashMap;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.storage.ReadOnlyException;
import org.keycloak.storage.StorageId;
import org.keycloak.storage.adapter.AbstractUserAdapterFederatedStorage;

import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

public class HuesUserAdapter extends AbstractUserAdapterFederatedStorage {

    private static final String ATTR_PHONE = "phone";
    private static final String ATTR_AVATAR_URL = "avatarUrl";
    private static final String ATTR_BIRTHDATE = "birthDate";
    private static final String ATTR_GENDER = "gender";
    private static final String ATTR_RELIGION_ID = "religionId";
    private static final String ATTR_PHONE_VERIFIED = "phoneVerified";
    private static final String ATTR_ENABLE = "enabled";
    private static final String ATTR_CREATED_AT = "createdAt";
    private static final String ATTR_UPDATED_AT = "updatedAt";
    private static final String ATTR_HOME_ADDRESS = "homeAddress";
    private static final String ATTR_TEMPORARY_ADDRESS = "temporaryAddress";
    private static final String ATTR_HOMETOWN_ADDRESS = "hometownAddress";

    // Granular Address Attributes
    private static final String ATTR_HOME_PROVINCE = "home_province_id";
    private static final String ATTR_HOME_WARD = "home_ward_id";
    private static final String ATTR_HOME_LINE = "home_address_line";

    private static final String ATTR_TEMP_PROVINCE = "temp_province_id";
    private static final String ATTR_TEMP_WARD = "temp_ward_id";
    private static final String ATTR_TEMP_LINE = "temp_address_line";

    private static final String ATTR_HOMETOWN_PROVINCE = "hometown_province_id";
    private static final String ATTR_HOMETOWN_WARD = "hometown_ward_id";
    private static final String ATTR_HOMETOWN_LINE = "hometown_address_line";

    private static final String ATTR_FULL_NAME = "fullName";
    private static final String LEGACY_ATTR_ADDRESS_PREFIX = "address_";

    private static final ZoneId SYSTEM_ZONE = ZoneId.systemDefault();

    private static final Set<String> MANAGED_DB_ATTRIBUTES = Set.of(
            UserModel.USERNAME,
            UserModel.EMAIL,
            UserModel.FIRST_NAME,
            UserModel.LAST_NAME,
            ATTR_FULL_NAME,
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
            ATTR_HOME_PROVINCE,
            ATTR_HOME_WARD,
            ATTR_HOME_LINE,
            ATTR_TEMP_PROVINCE,
            ATTR_TEMP_WARD,
            ATTR_TEMP_LINE,
            ATTR_HOMETOWN_PROVINCE,
            ATTR_HOMETOWN_WARD,
            ATTR_HOMETOWN_LINE,
            "avatar_url",
            "birthdate",
            "religion_id",
            "phone_verified",
            "enable",
            "created_at",
            "updated_at"
    );

    private final HuesUserEntity entity;
    private final ComponentModel storageModel;

    private Map<String, List<String>> cachedAttributes;

    public HuesUserAdapter(
            KeycloakSession session,
            RealmModel realm,
            ComponentModel model,
            HuesUserEntity entity
    ) {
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
        throw new ReadOnlyException("Username is read-only");
    }

    @Override
    public String getEmail() {
        return entity.getEmail();
    }

    @Override
    public void setEmail(String email) {
        throw new ReadOnlyException("Email is read-only");
    }

    @Override
    public String getFirstName() {
        return entity.getName();
    }

    @Override
    public void setFirstName(String firstName) {
        throw new ReadOnlyException("First name is read-only");
    }

    @Override
    public String getLastName() {
        // Return empty string instead of null for consistency
        return "";
    }

    @Override
    public void setLastName(String lastName) {
        throw new ReadOnlyException("Last name is read-only");
    }

    @Override
    public boolean isEnabled() {
        return entity.isEnabled();
    }

    @Override
    public void setEnabled(boolean enabled) {
        throw new ReadOnlyException("Enabled status is read-only");
    }

    @Override
    public boolean isEmailVerified() {
        Boolean verified = entity.getEmailVerified();
        return verified == null || verified;
    }

    @Override
    public void setEmailVerified(boolean verified) {
        throw new ReadOnlyException("Email verified status is read-only");
    }

    @Override
    public Long getCreatedTimestamp() {

        if (entity.getCreatedAt() != null) {
            return entity.getCreatedAt()
                    .atZone(SYSTEM_ZONE)
                    .toInstant()
                    .toEpochMilli();
        }

        if (entity.getUpdatedAt() != null) {
            return entity.getUpdatedAt()
                    .atZone(SYSTEM_ZONE)
                    .toInstant()
                    .toEpochMilli();
        }

        Long fallback = super.getCreatedTimestamp();

        return fallback != null
                ? fallback
                : System.currentTimeMillis();
    }

    @Override
    public void setCreatedTimestamp(Long timestamp) {
        throw new ReadOnlyException("Creation timestamp is read-only");
    }

    @Override
    public Map<String, List<String>> getAttributes() {

        if (cachedAttributes != null) {
            return cachedAttributes;
        }

        MultivaluedHashMap<String, String> attrs = new MultivaluedHashMap<>();

        attrs.putAll(super.getAttributes());

        attrs.keySet().removeIf(HuesUserAdapter::isManagedDbAttributeKey);

        putIfPresent(attrs, UserModel.USERNAME, entity.getUsername());
        putIfPresent(attrs, UserModel.EMAIL, entity.getEmail());
        putIfPresent(attrs, UserModel.FIRST_NAME, entity.getName());
        putIfPresent(attrs, ATTR_FULL_NAME, entity.getName());

        putIfPresent(attrs, ATTR_PHONE, entity.getPhone());
        putIfPresent(attrs, ATTR_AVATAR_URL, entity.getAvatarUrl());

        putIfPresent(
                attrs,
                ATTR_PHONE_VERIFIED,
                Boolean.toString(Boolean.TRUE.equals(entity.getPhoneVerified()))
        );

        putIfPresent(
                attrs,
                ATTR_ENABLE,
                Boolean.toString(entity.isEnabled())
        );

        if (entity.getBirthdate() != null) {
            putIfPresent(attrs, ATTR_BIRTHDATE, entity.getBirthdate().toString());
        }

        if (entity.getGender() != null) {
            putIfPresent(attrs, ATTR_GENDER, entity.getGender().toString());
        }

        if (entity.getReligionId() != null) {
            putIfPresent(attrs, ATTR_RELIGION_ID, entity.getReligionId().toString());
        }

        if (entity.getCreatedAt() != null) {
            putIfPresent(attrs, ATTR_CREATED_AT, entity.getCreatedAt().toString());
        }

        if (entity.getUpdatedAt() != null) {
            putIfPresent(attrs, ATTR_UPDATED_AT, entity.getUpdatedAt().toString());
        }

        if (entity.getAddresses() != null) {
            entity.getAddresses().stream()
                    .filter(Objects::nonNull)
                    .filter(address -> address.getAddressType() != null)
                    .forEach(address -> putAddressAttributes(attrs, address));
        }

        cachedAttributes = attrs;

        return cachedAttributes;
    }

    @Override
    public String getFirstAttribute(String name) {

        return switch (name) {

            case UserModel.USERNAME ->
                    entity.getUsername();

            case UserModel.EMAIL ->
                    entity.getEmail();

            case UserModel.FIRST_NAME, ATTR_FULL_NAME ->
                    entity.getName();

            case ATTR_PHONE ->
                    entity.getPhone();

            case ATTR_AVATAR_URL ->
                    entity.getAvatarUrl();

            case ATTR_PHONE_VERIFIED ->
                    Boolean.toString(Boolean.TRUE.equals(entity.getPhoneVerified()));

            case ATTR_ENABLE ->
                    Boolean.toString(entity.isEnabled());

            case ATTR_BIRTHDATE ->
                    entity.getBirthdate() != null
                            ? entity.getBirthdate().toString()
                            : null;

            case ATTR_GENDER ->
                    entity.getGender() != null
                            ? entity.getGender().toString()
                            : null;

            case ATTR_RELIGION_ID ->
                    entity.getReligionId() != null
                            ? entity.getReligionId().toString()
                            : null;

            case ATTR_HOME_PROVINCE -> getAddressPart(1, "province");
            case ATTR_HOME_WARD -> getAddressPart(1, "ward");
            case ATTR_HOME_LINE -> getAddressPart(1, "line");

            case ATTR_TEMP_PROVINCE -> getAddressPart(2, "province");
            case ATTR_TEMP_WARD -> getAddressPart(2, "ward");
            case ATTR_TEMP_LINE -> getAddressPart(2, "line");

            case ATTR_HOMETOWN_PROVINCE -> getAddressPart(3, "province");
            case ATTR_HOMETOWN_WARD -> getAddressPart(3, "ward");
            case ATTR_HOMETOWN_LINE -> getAddressPart(3, "line");

            default ->
                    super.getFirstAttribute(name);
        };
    }

    @Override
    public Stream<String> getAttributeStream(String name) {

        String value = getFirstAttribute(name);

        return Stream.ofNullable(value);

    }

    private static boolean isManagedDbAttributeKey(String name) {
        return MANAGED_DB_ATTRIBUTES.contains(name)
                || name.startsWith(LEGACY_ATTR_ADDRESS_PREFIX);
    }

    private static void putIfPresent(
            MultivaluedHashMap<String, String> attrs,
            String key,
            String value
    ) {

        if (value != null && !value.isBlank()) {
            attrs.putSingle(key, value);
        }
    }

    private static void putAddressAttributes(
            MultivaluedHashMap<String, String> attrs,
            HuesUserAddressEntity address
    ) {

        String key = switch (address.getAddressType()) {
            case 1 -> ATTR_HOME_ADDRESS;
            case 2 -> ATTR_TEMPORARY_ADDRESS;
            case 3 -> ATTR_HOMETOWN_ADDRESS;
            default -> null;
        };

        if (key == null) {
            return;
        }

        String fullAddress = address.getFullAddress();

        if (fullAddress != null && !fullAddress.isBlank()) {
            attrs.putSingle(key, fullAddress);
        }

        // Put granular attributes
        String prefix = switch (address.getAddressType()) {
            case 1 -> "home_";
            case 2 -> "temp_";
            case 3 -> "hometown_";
            default -> null;
        };

        if (prefix != null) {
            putIfPresent(attrs, prefix + "province_id", address.getProvinceId() != null ? address.getProvinceId().toString() : null);
            putIfPresent(attrs, prefix + "ward_id", address.getWardId() != null ? address.getWardId().toString() : null);
            putIfPresent(attrs, prefix + "address_line", address.getAddressLine());
        }
    }

    private String getAddressPart(int type, String part) {
        if (entity.getAddresses() == null) return null;

        return entity.getAddresses().stream()
                .filter(a -> a.getAddressType() != null && a.getAddressType() == type)
                .findFirst()
                .map(a -> switch (part) {
                    case "province" -> a.getProvinceId() != null ? a.getProvinceId().toString() : null;
                    case "ward" -> a.getWardId() != null ? a.getWardId().toString() : null;
                    case "line" -> a.getAddressLine();
                    default -> null;
                })
                .orElse(null);
    }
}