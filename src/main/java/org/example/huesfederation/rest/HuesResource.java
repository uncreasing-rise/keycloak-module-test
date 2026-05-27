package org.example.huesfederation.rest;

import jakarta.persistence.EntityManager;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.example.huesfederation.jpa.entities.HuesUserAddressEntity;
import org.example.huesfederation.jpa.entities.HuesUserEntity;
import org.keycloak.connections.jpa.JpaConnectionProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.services.managers.AppAuthManager;
import org.keycloak.services.managers.AuthenticationManager;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Custom REST Resource for Hues-specific user data management.
 * Accessible at /realms/{realm}/hues-api/profile
 */
public class HuesResource {

    private final KeycloakSession session;
    private final AuthenticationManager.AuthResult auth;
    private final EntityManager em;

    public HuesResource(KeycloakSession session) {
        this.session = session;
        this.auth = new AppAuthManager.BearerTokenAuthenticator(session).authenticate();
        this.em = session.getProvider(JpaConnectionProvider.class).getEntityManager();
    }

    @GET
    @Path("profile")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getUserProfile() {
        if (auth == null || auth.getUser() == null) {
            throw new NotAuthorizedException("Bearer token required");
        }

        String username = auth.getUser().getUsername();
        HuesUserEntity entity = em.find(HuesUserEntity.class, username);

        if (entity == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }

        return Response.ok(mapToRepresentation(entity)).build();
    }

    private UserProfileRepresentation mapToRepresentation(HuesUserEntity entity) {
        UserProfileRepresentation rep = new UserProfileRepresentation();
        rep.setUsername(entity.getUsername());
        rep.setEmail(entity.getEmail());
        rep.setName(entity.getName());
        rep.setPhone(entity.getPhone());
        rep.setCitizenId(entity.getCitizenId());
        rep.setAvatarUrl(entity.getAvatarUrl());
        rep.setBirthdate(entity.getBirthdate() != null ? entity.getBirthdate().toString() : null);
        rep.setGender(entity.getGender());
        
        if (entity.getAddresses() != null) {
            rep.setAddresses(entity.getAddresses().stream()
                    .map(this::mapAddress)
                    .collect(Collectors.toList()));
        }
        
        return rep;
    }

    private AddressRepresentation mapAddress(HuesUserAddressEntity addr) {
        AddressRepresentation rep = new AddressRepresentation();
        rep.setType(addr.getAddressType());
        rep.setProvinceId(addr.getProvinceId());
        rep.setWardId(addr.getWardId());
        rep.setAddressLine(addr.getAddressLine());
        rep.setFullAddress(addr.getFullAddress());
        return rep;
    }

    // --- Inner DTOs for JSON serialization ---

    public static class UserProfileRepresentation {
        private String username;
        private String email;
        private String name;
        private String phone;
        private String citizenId;
        private String avatarUrl;
        private String birthdate;
        private Integer gender;
        private List<AddressRepresentation> addresses;

        // Getters and Setters
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getCitizenId() { return citizenId; }
        public void setCitizenId(String citizenId) { this.citizenId = citizenId; }
        public String getAvatarUrl() { return avatarUrl; }
        public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
        public String getBirthdate() { return birthdate; }
        public void setBirthdate(String birthdate) { this.birthdate = birthdate; }
        public Integer getGender() { return gender; }
        public void setGender(Integer gender) { this.gender = gender; }
        public List<AddressRepresentation> getAddresses() { return addresses; }
        public void setAddresses(List<AddressRepresentation> addresses) { this.addresses = addresses; }
    }

    public static class AddressRepresentation {
        private Integer type;
        private Integer provinceId;
        private Integer wardId;
        private String addressLine;
        private String fullAddress;

        // Getters and Setters
        public Integer getType() { return type; }
        public void setType(Integer type) { this.type = type; }
        public Integer getProvinceId() { return provinceId; }
        public void setProvinceId(Integer provinceId) { this.provinceId = provinceId; }
        public Integer getWardId() { return wardId; }
        public void setWardId(Integer wardId) { this.wardId = wardId; }
        public String getAddressLine() { return addressLine; }
        public void setAddressLine(String addressLine) { this.addressLine = addressLine; }
        public String getFullAddress() { return fullAddress; }
        public void setFullAddress(String fullAddress) { this.fullAddress = fullAddress; }
    }
}
