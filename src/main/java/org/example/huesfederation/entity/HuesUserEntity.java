package org.example.huesfederation.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "hues_user",
        indexes = {
                @Index(name = "idx_hues_user_email",    columnList = "email"),
                @Index(name = "idx_hues_user_name",     columnList = "name"),
                @Index(name = "idx_hues_user_phone",    columnList = "phone"),
                @Index(name = "idx_hues_user_enabled",  columnList = "enable")
        }
)
@NamedQueries({
        @NamedQuery(
                name  = HuesUserEntity.QUERY_GET_BY_EMAIL,
                query = "SELECT u FROM HuesUserEntity u WHERE u.email = :email"),
        @NamedQuery(
                name  = HuesUserEntity.QUERY_GET_COUNT,
                query = "SELECT COUNT(u) FROM HuesUserEntity u")
})
@NamedEntityGraph(
        name = HuesUserEntity.GRAPH_USER_WITH_ADDRESSES,
        attributeNodes = {
                @NamedAttributeNode("addresses")
        }
)
public class HuesUserEntity {

    public static final String QUERY_GET_BY_EMAIL = "HuesUserEntity.getByEmail";
    public static final String QUERY_GET_COUNT    = "HuesUserEntity.getCount";
    public static final String GRAPH_USER_WITH_ADDRESSES = "HuesUserEntity.userWithAddresses";

    @Id
    @Column(name = "username", nullable = false, length = 50)
    private String username;

    @Column(name = "email", nullable = false, unique = true, length = 100)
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

    @Column(name = "religion_id")
    private Integer religionId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "enable")
    private Boolean enabled;

    @OneToMany(
            mappedBy    = "user",
            fetch       = FetchType.LAZY,
            cascade     = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<HuesUserAddressEntity> addresses = new ArrayList<>();

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Boolean getEmailVerified() { return emailVerified; }
    public void setEmailVerified(Boolean emailVerified) { this.emailVerified = emailVerified; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalDate getBirthdate() { return birthdate; }
    public void setBirthdate(LocalDate birthdate) { this.birthdate = birthdate; }

    public Integer getGender() { return gender; }
    public void setGender(Integer gender) { this.gender = gender; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Boolean getPhoneVerified() { return phoneVerified; }
    public void setPhoneVerified(Boolean phoneVerified) { this.phoneVerified = phoneVerified; }

    public Integer getReligionId() { return religionId; }
    public void setReligionId(Integer religionId) { this.religionId = religionId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public boolean isEnabled() { return enabled == null || enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }

    public List<HuesUserAddressEntity> getAddresses() { return addresses; }
    public void setAddresses(List<HuesUserAddressEntity> addresses) {
        this.addresses = addresses != null ? addresses : new ArrayList<>();
    }

    @PrePersist
    protected void onCreate() {
        validateEnumLikeFields();
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        validateEnumLikeFields();
        updatedAt = LocalDateTime.now();
    }

    private void validateEnumLikeFields() {
        if (gender != null && gender != 1 && gender != 2) {
            throw new IllegalArgumentException(
                    "gender must be 1 (male) or 2 (female), got: " + gender);
        }
    }
}