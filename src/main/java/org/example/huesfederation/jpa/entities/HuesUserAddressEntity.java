package org.example.huesfederation.jpa.entities;

import jakarta.persistence.*;
import org.jboss.logging.Logger;

/**
 * Address Entity for Hues Federation.
 * Supports multiple address types with efficient lookup.
 */
@Entity
@Table(name = "hues_user_address")
public class HuesUserAddressEntity {

    private static final Logger logger = Logger.getLogger(HuesUserAddressEntity.class);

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

    // Standard getters and setters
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

    /**
     * Concatenates address parts into a single string.
     * Optimized for performance.
     */
    public String getFullAddress() {
        if (provinceId == null && wardId == null && (addressLine == null || addressLine.isBlank())) {
            return null;
        }
        
        StringBuilder sb = new StringBuilder(64);
        if (provinceId != null) sb.append(provinceId);
        
        if (wardId != null) {
            if (!sb.isEmpty()) sb.append('|');
            sb.append(wardId);
        }
        
        if (addressLine != null && !addressLine.isBlank()) {
            if (!sb.isEmpty()) sb.append('|');
            sb.append(addressLine.trim());
        }
        
        return sb.isEmpty() ? null : sb.toString();
    }

    @PrePersist
    @PreUpdate
    protected void validate() {
        if (addressType == null || addressType < 1 || addressType > 3) {
            String msg = "Invalid addressType: " + addressType + ". Must be 1, 2, or 3.";
            logger.error(msg);
            throw new IllegalArgumentException(msg);
        }
    }
}
