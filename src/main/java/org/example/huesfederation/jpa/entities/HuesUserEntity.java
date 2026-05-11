package org.example.huesfederation.jpa.entities;

import jakarta.persistence.*;
import org.jboss.logging.Logger;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "hues_user",
        indexes = {
                @Index(name = "idx_hues_user_email", columnList = "email"),
                @Index(name = "idx_hues_user_name", columnList = "name"),
                @Index(name = "idx_hues_user_phone", columnList = "phone"),
                @Index(name = "idx_hues_user_citizen_id", columnList = "citizen_id"),
                @Index(name = "idx_hues_user_enabled", columnList = "enabled")
        }
)
@NamedQueries({
        @NamedQuery(
                name = HuesUserEntity.QUERY_GET_BY_EMAIL,
                query = "SELECT u FROM HuesUserEntity u WHERE u.email = :email"
        ),
        @NamedQuery(
                name = HuesUserEntity.QUERY_GET_COUNT,
                query = "SELECT COUNT(u) FROM HuesUserEntity u"
        )
})
@NamedEntityGraph(
        name = HuesUserEntity.GRAPH_USER_WITH_ADDRESSES,
        attributeNodes = {
                @NamedAttributeNode("addresses")
        }
)
public class HuesUserEntity {

    private static final Logger logger =
            Logger.getLogger(HuesUserEntity.class);

    public static final String QUERY_GET_BY_EMAIL =
            "HuesUserEntity.getByEmail";

    public static final String QUERY_GET_COUNT =
            "HuesUserEntity.getCount";

    public static final String GRAPH_USER_WITH_ADDRESSES =
            "HuesUserEntity.userWithAddresses";

    @Id
    @Column(name = "username", nullable = false, length = 50)
    private String username;

    @Column(name = "email", unique = true, length = 100)
    private String email;

    @Column(name = "email_verified")
    private Boolean emailVerified;

    @Column(name = "name", length = 100)
    private String name;

    @Column(name = "birthdate")
    private LocalDate birthdate;

    @Column(name = "gender")
    private Integer gender;

    @Column(name = "avatar_url", length = 512)
    private String avatarUrl;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "phone_verified")
    private Boolean phoneVerified;

    @Column(name = "password", length = 255)
    private String passwordHash;

    @Column(name = "religion_id")
    private Integer religionId;

    @Column(name = "citizen_id", length = 20, unique = true)
    private String citizenId;

    @Column(name = "enabled")
    private Boolean enabled;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(
            mappedBy = "user",
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<HuesUserAddressEntity> addresses =
            new ArrayList<>();

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Boolean getEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(Boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDate getBirthdate() {
        return birthdate;
    }

    public void setBirthdate(LocalDate birthdate) {
        this.birthdate = birthdate;
    }

    public Integer getGender() {
        return gender;
    }

    public void setGender(Integer gender) {
        this.gender = gender;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Boolean getPhoneVerified() {
        return phoneVerified;
    }

    public void setPhoneVerified(Boolean phoneVerified) {
        this.phoneVerified = phoneVerified;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Integer getReligionId() {
        return religionId;
    }

    public void setReligionId(Integer religionId) {
        this.religionId = religionId;
    }

    public String getCitizenId() {
        return citizenId;
    }

    public void setCitizenId(String citizenId) {
        this.citizenId = citizenId;
    }

    public boolean isEnabled() {
        return enabled == null || enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<HuesUserAddressEntity> getAddresses() {
        return addresses;
    }

    public void setAddresses(List<HuesUserAddressEntity> addresses) {
        this.addresses =
                addresses != null ? addresses : new ArrayList<>();
    }

    @PrePersist
    protected void onCreate() {
        validate();

        LocalDateTime now = LocalDateTime.now();

        if (createdAt == null) {
            createdAt = now;
        }

        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        validate();
        updatedAt = LocalDateTime.now();
    }

    private void validate() {
        if (gender != null && gender != 1 && gender != 2) {

            String msg =
                    "Invalid gender: " + gender;

            logger.error(msg);

            throw new IllegalArgumentException(msg);
        }
    }
}
