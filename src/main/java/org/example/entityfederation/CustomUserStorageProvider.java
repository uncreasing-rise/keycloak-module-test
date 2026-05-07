package org.example.entityfederation;

import javax.persistence.EntityManager;
import javax.persistence.TypedQuery;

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

    public CustomUserStorageProvider(
            KeycloakSession session,
            ComponentModel model,
            EntityManager em) {

        this.session = session;
        this.model = model;
        this.em = em;
    }

    @Override
    public void close() {
    }

    @Override
    public UserModel getUserById(String id, RealmModel realm) {
        String externalId = StorageId.externalId(id);
        CustomUserEntity entity = em.find(CustomUserEntity.class, externalId);
        return entity == null ? null : toAdapter(realm, entity);
    }

    @Override
    public UserModel getUserByUsername(String username, RealmModel realm) {
        return em.createNamedQuery("getUserByUsername", CustomUserEntity.class)
            .setParameter("username", username)
            .setMaxResults(1)
            .getResultStream()
            .findFirst()
            .map(entity -> toAdapter(realm, entity))
            .orElse(null);
    }

    @Override
    public UserModel getUserByEmail(String email, RealmModel realm) {
        return em.createNamedQuery("getUserByEmail", CustomUserEntity.class)
            .setParameter("email", email)
            .setMaxResults(1)
            .getResultStream()
            .findFirst()
            .map(entity -> toAdapter(realm, entity))
            .orElse(null);
    }

    @Override
    public Stream<UserModel> searchForUserStream(
            RealmModel realm,
            Map<String, String> params,
            Integer first,
            Integer max) {

        String search    = params.get(UserModel.SEARCH);
        String username  = params.get(UserModel.USERNAME);
        String email     = params.get(UserModel.EMAIL);
        String firstName = params.get(UserModel.FIRST_NAME);
        String lastName  = params.get(UserModel.LAST_NAME);

        if ((search == null || search.isBlank() || "*".equals(search.trim()))
                && (username  == null || username.isBlank())
                && (email     == null || email.isBlank())
                && (firstName == null || firstName.isBlank())
                && (lastName  == null || lastName.isBlank())) {

            return getAllUsersStream(realm, first, max);
        }

        if ((firstName != null && !firstName.isBlank())
                || (lastName != null && !lastName.isBlank())) {
            logger.warnf(
                    "searchForUserStream: firstName/lastName filter requested but "
                            + "not supported by this provider — returning all users.");
            return getAllUsersStream(realm, first, max);
        }

        String term = (search != null && !search.isBlank() && !"*".equals(search.trim()))
                ? search.trim()
                : (username != null && !username.isBlank() ? username : email);

        return searchByTerm(realm, term, first, max);
    }

    @Override
    public java.util.List<UserModel> searchForUser(
            java.util.Map<String, String> params,
            RealmModel realm,
            int first,
            int max) {
        return searchForUserStream(realm, params, Integer.valueOf(first), Integer.valueOf(max)).toList();
    }

    @Override
    public java.util.List<UserModel> searchForUser(java.util.Map<String, String> params, RealmModel realm) {
        return searchForUserStream(realm, params, null, null).toList();
    }

    @Override
    public java.util.List<UserModel> searchForUser(String search, RealmModel realm, int first, int max) {
        java.util.Map<String, String> params = java.util.Map.of(UserModel.SEARCH, search);
        return searchForUserStream(realm, params, Integer.valueOf(first), Integer.valueOf(max)).toList();
    }

    @Override
    public java.util.List<UserModel> searchForUser(String search, RealmModel realm) {
        java.util.Map<String, String> params = java.util.Map.of(UserModel.SEARCH, search);
        return searchForUserStream(realm, params, null, null).toList();
    }

    @Override
    public int getUsersCount(RealmModel realm) {
        Long count = em.createQuery(
                        "select count(u) from CustomUserEntity u",
                        Long.class)
                .getSingleResult();
        return count.intValue();
    }

    @Override
    public boolean supportsCredentialType(String credentialType) {
        return PasswordCredentialModel.TYPE.equals(credentialType);
    }

    @Override
    public boolean isConfiguredFor(
            RealmModel realm,
            UserModel user,
            String credentialType) {
        return supportsCredentialType(credentialType);
    }

    @Override
    public boolean isValid(
            RealmModel realm,
            UserModel user,
            CredentialInput input) {

        if (!supportsCredentialType(input.getType())) {
            return false;
        }

        CustomUserEntity entity = em.find(
                CustomUserEntity.class,
                StorageId.externalId(user.getId()));

        if (entity == null) {
            return false;
        }

        String storedHash = entity.getPassword();
        if (storedHash == null || storedHash.isBlank()) {
            return false;
        }

        try {
            return BCrypt.checkpw(input.getChallengeResponse(), storedHash);
        } catch (Exception e) {
            logger.warnf(e, "BCrypt check failed for user '%s'", user.getUsername());
            return false;
        }
    }

    @Override
    public Stream<UserModel> getGroupMembersStream(
            RealmModel realm,
            GroupModel group,
            Integer first,
            Integer max) {
        return Stream.empty();
    }

    @Override
    public java.util.List<UserModel> getGroupMembers(
            RealmModel realm,
            GroupModel group,
            int first,
            int max) {
        return getGroupMembersStream(realm, group, Integer.valueOf(first), Integer.valueOf(max))
                .toList();
    }

    @Override
    public java.util.List<UserModel> getGroupMembers(RealmModel realm, GroupModel group) {
        return getGroupMembersStream(realm, group, null, null).toList();
    }

    @Override
    public Stream<UserModel> searchForUserByUserAttributeStream(
            RealmModel realm,
            String attrName,
            String attrValue) {
        return Stream.empty();
    }

    @Override
    public java.util.List<UserModel> searchForUserByUserAttribute(
            String attrName,
            String attrValue,
            RealmModel realm) {
        return searchForUserByUserAttributeStream(realm, attrName, attrValue)
                .toList();
    }
    private Stream<UserModel> getAllUsersStream(
            RealmModel realm, Integer first, Integer max) {

        var query = em.createNamedQuery("getAllUsers", CustomUserEntity.class);
        applyPaging(query, first, max);

        return query.getResultStream()
            .map(entity -> toAdapter(realm, entity));
    }

    @Override
    public java.util.List<UserModel> getUsers(RealmModel realm, int first, int max) {
        return getAllUsersStream(realm, Integer.valueOf(first), Integer.valueOf(max)).toList();
    }

    @Override
    public java.util.List<UserModel> getUsers(RealmModel realm) {
        return getAllUsersStream(realm, null, null).toList();
    }

    private Stream<UserModel> searchByTerm(
            RealmModel realm, String term, Integer first, Integer max) {

        TypedQuery<CustomUserEntity> query = em.createQuery(
            "select u from CustomUserEntity u where lower(u.username) like lower(:search) or lower(u.email) like lower(:search)",
            CustomUserEntity.class);

        query.setParameter("search", "%" + term + "%");
        applyPaging(query, first, max);

        return query.getResultStream()
                .map(entity -> toAdapter(realm, entity));
    }

    private void applyPaging(TypedQuery<?> query, Integer first, Integer max) {
        if (first != null) {
            if (first >= 0) query.setFirstResult(first);
            else logger.warnf("applyPaging: negative 'first' %d ignored.", first);
        }
        if (max != null) {
            if (max >= 0) query.setMaxResults(max);
            else logger.warnf("applyPaging: negative 'max' %d ignored.", max);
        }
    }

    private UserModel toAdapter(RealmModel realm, CustomUserEntity entity) {
        return new CustomUserAdapter(session, realm, model, entity);
    }

    @Override
    public UserModel addUser(
            RealmModel realm,
            String username) {

        logger.infov(
                "Creating new external user: {0}",
                username);

        CustomUserEntity entity =
                new CustomUserEntity();

        entity.setId(
                java.util.UUID.randomUUID()
                        .toString());

        entity.setUsername(
                username);

        em.persist(entity);

        return toAdapter(
                realm,
                entity);
    }

    @Override
    public boolean removeUser(
            RealmModel realm,
            UserModel user) {

        String externalId =
                StorageId.externalId(
                        user.getId());

        CustomUserEntity entity =
                em.find(
                        CustomUserEntity.class,
                        externalId);

        if (entity == null) {
            logger.warnv(
                    "Cannot remove user, not found: {0}",
                    externalId);

            return false;
        }

        em.remove(entity);

        logger.infov(
                "Removed external user: {0}",
                user.getUsername());

        return true;
    }
}
