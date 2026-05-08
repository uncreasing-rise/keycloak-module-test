package org.example.entityfederation;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;

import org.jboss.logging.Logger;

import org.keycloak.component.ComponentModel;
import org.keycloak.credential.CredentialInput;
import org.keycloak.credential.CredentialInputValidator;

import org.keycloak.models.*;
import org.keycloak.models.credential.PasswordCredentialModel;

import org.keycloak.storage.StorageId;
import org.keycloak.storage.UserStorageProvider;
import org.keycloak.storage.user.UserLookupProvider;
import org.keycloak.storage.user.UserQueryProvider;
import org.keycloak.storage.user.UserRegistrationProvider;

import org.mindrot.jbcrypt.BCrypt;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Enhanced User Storage Provider for Entity Federation.
 * Improved search robustness and error handling.
 */
public class CustomUserStorageProvider implements
        UserStorageProvider,
        UserLookupProvider,
        UserQueryProvider,
        CredentialInputValidator,
        UserRegistrationProvider {

    private static final Logger logger = Logger.getLogger(CustomUserStorageProvider.class);

    private final KeycloakSession session;
    private final ComponentModel model;
    private final EntityManager em;

    public CustomUserStorageProvider(KeycloakSession session, ComponentModel model, EntityManager em) {
        this.session = session;
        this.model   = model;
        this.em      = em;
    }

    @Override
    public void close() {}

    @Override
    public UserModel getUserById(RealmModel realm, String id) {
        String externalId = StorageId.externalId(id);
        if (externalId == null) return null;
        
        try {
            CustomUserEntity entity = em.find(CustomUserEntity.class, externalId);
            return entity == null ? null : toAdapter(realm, entity);
        } catch (PersistenceException e) {
            logger.error("Failed to find user by id", e);
            throw new IllegalStateException("User lookup by id failed", e);
        }
    }

    @Override
    public UserModel getUserByUsername(RealmModel realm, String username) {
        if (username == null || username.isBlank()) return null;
        
        try {
            return em.createNamedQuery("getUserByUsername", CustomUserEntity.class)
                    .setParameter("username", username)
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst()
                    .map(e -> toAdapter(realm, e))
                    .orElse(null);
        } catch (PersistenceException e) {
            logger.error("Failed to find user by username", e);
            throw new IllegalStateException("User lookup by username failed", e);
        }
    }

    @Override
    public UserModel getUserByEmail(RealmModel realm, String email) {
        if (email == null || email.isBlank()) return null;
        
        try {
            return em.createNamedQuery("getUserByEmail", CustomUserEntity.class)
                    .setParameter("email", email)
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst()
                    .map(e -> toAdapter(realm, e))
                    .orElse(null);
        } catch (PersistenceException e) {
            logger.error("Failed to find user by email", e);
            throw new IllegalStateException("User lookup by email failed", e);
        }
    }

    @Override
    public int getUsersCount(RealmModel realm) {
        try {
            return em.createQuery("SELECT COUNT(u) FROM CustomUserEntity u", Long.class)
                    .getSingleResult()
                    .intValue();
        } catch (PersistenceException e) {
            logger.error("Failed to count users", e);
            throw new IllegalStateException("User count query failed", e);
        }
    }

    @Override
    public Stream<UserModel> searchForUserStream(RealmModel realm, Map<String, String> params, Integer first, Integer max) {
        String search = resolveSearchTerm(params);

        if (search == null || search.isBlank() || "*".equals(search.trim())) {
            return getAllUsersStream(realm, first, max);
        }

        return searchByTerm(realm, search.trim(), first, max);
    }

    private String resolveSearchTerm(Map<String, String> params) {
        if (params == null || params.isEmpty()) return null;
        String term = params.get(UserModel.SEARCH);
        if (term == null) term = params.get(UserModel.USERNAME);
        if (term == null) term = params.get(UserModel.EMAIL);
        return term;
    }

    @Override
    public Stream<UserModel> getGroupMembersStream(RealmModel realm, GroupModel group, Integer first, Integer max) {
        return Stream.empty();
    }

    @Override
    public Stream<UserModel> searchForUserByUserAttributeStream(RealmModel realm, String attrName, String attrValue) {
        return Stream.empty();
    }

    @Override
    public boolean supportsCredentialType(String credentialType) {
        return PasswordCredentialModel.TYPE.equals(credentialType);
    }

    @Override
    public boolean isConfiguredFor(RealmModel realm, UserModel user, String credentialType) {
        return supportsCredentialType(credentialType);
    }

    @Override
    public boolean isValid(RealmModel realm, UserModel user, CredentialInput input) {
        if (!supportsCredentialType(input.getType())) return false;

        String externalId = StorageId.externalId(user.getId());
        CustomUserEntity entity = em.find(CustomUserEntity.class, externalId);

        if (entity == null || entity.getPassword() == null || entity.getPassword().isBlank()) {
            return false;
        }

        String challengeResponse = input.getChallengeResponse();
        if (challengeResponse == null) {
            return false;
        }

        try {
            return BCrypt.checkpw(challengeResponse, entity.getPassword());
        } catch (IllegalArgumentException e) {
            logger.warn("BCrypt check failed for external credential", e);
            return false;
        }
    }

    @Override
    public UserModel addUser(RealmModel realm, String username) {
        logger.info("Adding new external user");
        try {
            CustomUserEntity entity = new CustomUserEntity();
            entity.setId(UUID.randomUUID().toString());
            entity.setUsername(username);
            entity.setEnabled(true);
            entity.setEmailVerified(false);
            em.persist(entity);
            return toAdapter(realm, entity);
        } catch (PersistenceException e) {
            logger.error("Failed to add user", e);
            throw new IllegalStateException("User creation failed", e);
        }
    }

    @Override
    public boolean removeUser(RealmModel realm, UserModel user) {
        String externalId = StorageId.externalId(user.getId());
        try {
            CustomUserEntity entity = em.find(CustomUserEntity.class, externalId);
            if (entity != null) {
                em.remove(entity);
                logger.info("Removed external user");
                return true;
            }
            return false;
        } catch (PersistenceException e) {
            logger.error("Failed to remove user", e);
            throw new IllegalStateException("User removal failed", e);
        }
    }

    private Stream<UserModel> getAllUsersStream(RealmModel realm, Integer first, Integer max) {
        var query = em.createNamedQuery("getAllUsers", CustomUserEntity.class);
        if (first != null && first >= 0) query.setFirstResult(first);
        if (max != null && max >= 0) query.setMaxResults(max);
        return query.getResultStream().map(e -> toAdapter(realm, e));
    }

    private Stream<UserModel> searchByTerm(RealmModel realm, String term, Integer first, Integer max) {
        TypedQuery<CustomUserEntity> query = em.createQuery(
                "SELECT u FROM CustomUserEntity u " +
                        "WHERE lower(u.username) LIKE lower(:search) " +
                        "   OR lower(u.email)    LIKE lower(:search)",
                CustomUserEntity.class);
        query.setParameter("search", "%" + term + "%");
        if (first != null && first >= 0) query.setFirstResult(first);
        if (max != null && max >= 0) query.setMaxResults(max);
        return query.getResultStream().map(e -> toAdapter(realm, e));
    }

    private UserModel toAdapter(RealmModel realm, CustomUserEntity entity) {
        return new CustomUserAdapter(session, realm, model, entity);
    }
}
