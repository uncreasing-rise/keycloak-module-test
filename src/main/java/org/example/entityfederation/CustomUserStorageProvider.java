package org.example.entityfederation;

import jakarta.persistence.EntityManager;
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

public class CustomUserStorageProvider implements
        UserStorageProvider,
        UserLookupProvider,
        UserQueryProvider,
        CredentialInputValidator,
        UserRegistrationProvider {

    private static final Logger logger =
            Logger.getLogger(CustomUserStorageProvider.class);

    private final KeycloakSession session;
    private final ComponentModel model;
    private final EntityManager em;

    public CustomUserStorageProvider(KeycloakSession session,
                                     ComponentModel model,
                                     EntityManager em) {
        this.session = session;
        this.model   = model;
        this.em      = em;
    }

    @Override
    public void close() {}

    @Override
    public UserModel getUserById(RealmModel realm, String id) {
        String externalId = StorageId.externalId(id);
        CustomUserEntity entity = em.find(CustomUserEntity.class, externalId);
        return entity == null ? null : toAdapter(realm, entity);
    }

    @Override
    public UserModel getUserByUsername(RealmModel realm, String username) {
        return em.createNamedQuery("getUserByUsername", CustomUserEntity.class)
                .setParameter("username", username)
                .setMaxResults(1)
                .getResultStream()
                .findFirst()
                .map(e -> toAdapter(realm, e))
                .orElse(null);
    }

    @Override
    public UserModel getUserByEmail(RealmModel realm, String email) {
        return em.createNamedQuery("getUserByEmail", CustomUserEntity.class)
                .setParameter("email", email)
                .setMaxResults(1)
                .getResultStream()
                .findFirst()
                .map(e -> toAdapter(realm, e))
                .orElse(null);
    }

    @Override
    public int getUsersCount(RealmModel realm) {
        return em.createQuery("SELECT COUNT(u) FROM CustomUserEntity u", Long.class)
                .getSingleResult()
                .intValue();
    }

    @Override
    public Stream<UserModel> searchForUserStream(RealmModel realm,
                                                 Map<String, String> params,
                                                 Integer first,
                                                 Integer max) {
        if (params == null) params = Map.of();

        String search    = params.get(UserModel.SEARCH);
        String username  = params.get(UserModel.USERNAME);
        String email     = params.get(UserModel.EMAIL);
        String firstName = params.get(UserModel.FIRST_NAME);
        String lastName  = params.get(UserModel.LAST_NAME);

        boolean noFilter = (search == null || search.isBlank() || "*".equals(search.trim()))
                && (username  == null || username.isBlank())
                && (email     == null || email.isBlank())
                && (firstName == null || firstName.isBlank())
                && (lastName  == null || lastName.isBlank());

        if (noFilter) {
            return getAllUsersStream(realm, first, max);
        }

        if ((firstName != null && !firstName.isBlank())
                || (lastName != null && !lastName.isBlank())) {
            logger.warnf("searchForUserStream: firstName/lastName filter not supported — returning all users.");
            return getAllUsersStream(realm, first, max);
        }

        String term = (search != null && !search.isBlank() && !"*".equals(search.trim()))
                ? search.trim()
                : (username != null && !username.isBlank() ? username : email);

        return searchByTerm(realm, term, first, max);
    }

    @Override
    public Stream<UserModel> getGroupMembersStream(RealmModel realm,
                                                   GroupModel group,
                                                   Integer first,
                                                   Integer max) {
        return Stream.empty();
    }

    @Override
    public Stream<UserModel> getRoleMembersStream(RealmModel realm,
                                                  RoleModel role,
                                                  Integer first,
                                                  Integer max) {
        return Stream.empty();
    }

    @Override
    public Stream<UserModel> searchForUserByUserAttributeStream(RealmModel realm,
                                                                String attrName,
                                                                String attrValue) {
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

        CustomUserEntity entity = em.find(CustomUserEntity.class,
                StorageId.externalId(user.getId()));

        if (entity == null) return false;

        String storedHash = entity.getPassword();
        if (storedHash == null || storedHash.isBlank()) return false;

        try {
            return BCrypt.checkpw(input.getChallengeResponse(), storedHash);
        } catch (Exception e) {
            logger.warnf(e, "BCrypt check failed for user '%s'", user.getUsername());
            return false;
        }
    }

    @Override
    public UserModel addUser(RealmModel realm, String username) {
        logger.infov("Creating new external user: {0}", username);

        CustomUserEntity entity = new CustomUserEntity();
        entity.setId(UUID.randomUUID().toString());
        entity.setUsername(username);
        em.persist(entity);

        return toAdapter(realm, entity);
    }

    @Override
    public boolean removeUser(RealmModel realm, UserModel user) {
        String externalId = StorageId.externalId(user.getId());
        CustomUserEntity entity = em.find(CustomUserEntity.class, externalId);

        if (entity == null) {
            logger.warnv("Cannot remove user, not found: {0}", externalId);
            return false;
        }

        em.remove(entity);
        logger.infov("Removed external user: {0}", user.getUsername());
        return true;
    }

    private Stream<UserModel> getAllUsersStream(RealmModel realm, Integer first, Integer max) {
        var query = em.createNamedQuery("getAllUsers", CustomUserEntity.class);
        applyPaging(query, first, max);
        return query.getResultStream().map(e -> toAdapter(realm, e));
    }

    private Stream<UserModel> searchByTerm(RealmModel realm, String term,
                                           Integer first, Integer max) {
        TypedQuery<CustomUserEntity> query = em.createQuery(
                "SELECT u FROM CustomUserEntity u " +
                        "WHERE lower(u.username) LIKE lower(:search) " +
                        "   OR lower(u.email)    LIKE lower(:search)",
                CustomUserEntity.class);
        query.setParameter("search", "%" + term + "%");
        applyPaging(query, first, max);
        return query.getResultStream().map(e -> toAdapter(realm, e));
    }

    private void applyPaging(TypedQuery<?> query, Integer first, Integer max) {
        if (first != null && first >= 0) query.setFirstResult(first);
        if (max   != null && max   >= 0) query.setMaxResults(max);
    }

    private UserModel toAdapter(RealmModel realm, CustomUserEntity entity) {
        return new CustomUserAdapter(session, realm, model, entity);
    }
}