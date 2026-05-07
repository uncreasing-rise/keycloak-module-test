package org.example.huesfederation.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "hues_user_address")
public class HuesUserAddressEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "username", referencedColumnName = "username", nullable = false)
    private HuesUserEntity user;

    @Column(name = "address_type", nullable = false)
    private Integer addressType;

    @Column(name = "province_id")
    private Integer provinceId;

    @Column(name = "ward_id")
    private Integer wardId;

    @Column(name = "address_line")
    private String addressLine;

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public HuesUserEntity getUser() { return user; }
    public void setUser(HuesUserEntity user) { this.user = user; }

    public Integer getAddressType() { return addressType; }
    public void setAddressType(Integer addressType) { this.addressType = addressType; }

    public Integer getProvinceId() { return provinceId; }
    public void setProvinceId(Integer provinceId) { this.provinceId = provinceId; }

    public Integer getWardId() { return wardId; }
    public void setWardId(Integer wardId) { this.wardId = wardId; }

    public String getAddressLine() { return addressLine; }
    public void setAddressLine(String addressLine) { this.addressLine = addressLine; }

    public String getFullAddress() {
        StringBuilder sb = new StringBuilder(64);
        appendPart(sb, provinceId);
        appendPart(sb, wardId);
        appendPart(sb, addressLine);
        return sb.isEmpty() ? null : sb.toString();
    }

    @PrePersist
    @PreUpdate
    protected void validateType() {
        if (addressType == null || addressType < 1 || addressType > 3) {
            throw new IllegalArgumentException("addressType must be 1, 2, or 3");
        }
    }

    private static void appendPart(StringBuilder target, Object value) {
        if (value == null) return;
        if (!target.isEmpty()) target.append('|');
        target.append(value);
    }
}