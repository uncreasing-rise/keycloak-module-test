package org.example.huesfederation.provider;

import javax.persistence.EntityManager;
import org.example.huesfederation.entity.HuesUserEntity;
import org.example.huesfederation.model.HuesUserAdapter;
import org.keycloak.component.ComponentModel;
import org.keycloak.connections.jpa.JpaConnectionProvider;
import org.keycloak.models.*;
import org.keycloak.storage.*;
import org.keycloak.storage.user.*;

import java.util.Map;
import java.util.stream.Stream;

public class HuesUserStorageProvider implements UserStorageProvider, UserLookupProvider, UserQueryProvider {
    private final KeycloakSession session;
    private final ComponentModel model;
    private final EntityManager em;

    public HuesUserStorageProvider(KeycloakSession session, ComponentModel model) {
        this.session = session;
        this.model = model;
        this.em = session.getProvider(JpaConnectionProvider.class).getEntityManager();
    }

    @Override
    public UserModel getUserByUsername(String username, RealmModel realm) {
        if (username == null || username.isBlank()) {
            return null;
        }
        HuesUserEntity user = em.find(HuesUserEntity.class, username);
        return user == null ? null : toAdapter(realm, user);
    }

    @Override
    public UserModel getUserByEmail(String email, RealmModel realm) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return em.createNamedQuery(HuesUserEntity.QUERY_GET_BY_EMAIL, HuesUserEntity.class)
                .setParameter("email", email)
                .setMaxResults(1)
                .getResultStream()
                .findFirst()
                .map(u -> toAdapter(realm, u))
                .orElse(null);
    }

    @Override
    public UserModel getUserById(String id, RealmModel realm) {
        String externalId = StorageId.externalId(id);
        return getUserByUsername(externalId != null ? externalId : id, realm);
    }

    @Override
    public Stream<UserModel> searchForUserStream(RealmModel realm, Map<String, String> params, Integer first, Integer max) {
        if (params == null) {
            params = Map.of();
        }
        String search = params.get(UserModel.SEARCH);
        String username = params.get(UserModel.USERNAME);
        String email = params.get(UserModel.EMAIL);

        String term = null;
        if (search != null && !search.isBlank() && !"*".equals(search.trim())) {
            term = search.trim();
        } else if (username != null && !username.isBlank()) {
            term = username.trim();
        } else if (email != null && !email.isBlank()) {
            term = email.trim();
        }

        var query = (term == null)
            ? em.createQuery("SELECT u FROM HuesUserEntity u", HuesUserEntity.class)
            : em.createQuery(
                "SELECT u FROM HuesUserEntity u WHERE lower(u.username) LIKE lower(:search) OR lower(u.email) LIKE lower(:search) OR lower(u.name) LIKE lower(:search)",
                HuesUserEntity.class
            ).setParameter("search", "%" + term + "%");

        if (first != null && first >= 0) {
            query.setFirstResult(first);
        }
        if (max != null && max >= 0) {
            query.setMaxResults(max);
        }
        return query.getResultStream().map(u -> toAdapter(realm, u));
    }

    @Override
    public java.util.List<UserModel> searchForUser(java.util.Map<String, String> params, RealmModel realm, int first, int max) {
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

    @Override public int getUsersCount(RealmModel realm) {
        return em.createNamedQuery(HuesUserEntity.QUERY_GET_COUNT, Number.class)
                .getSingleResult()
                .intValue();
    }

    @Override
    public java.util.List<UserModel> getUsers(RealmModel realm, int first, int max) {
        java.util.Map<String, String> params = Map.of();
        return searchForUserStream(realm, params, Integer.valueOf(first), Integer.valueOf(max)).toList();
    }

    @Override
    public java.util.List<UserModel> getUsers(RealmModel realm) {
        java.util.Map<String, String> params = Map.of();
        return searchForUserStream(realm, params, null, null).toList();
    }

    // Các hàm bắt buộc cho Keycloak 24
    @Override public Stream<UserModel> getGroupMembersStream(RealmModel realm, GroupModel group, Integer first, Integer max) { return Stream.empty(); }
    @Override
    public java.util.List<UserModel> getGroupMembers(RealmModel realm, GroupModel group, int first, int max) {
        return getGroupMembersStream(realm, group, Integer.valueOf(first), Integer.valueOf(max)).toList();
    }

    @Override
    public java.util.List<UserModel> getGroupMembers(RealmModel realm, GroupModel group) {
        return getGroupMembersStream(realm, group, null, null).toList();
    }
    @Override public Stream<UserModel> getRoleMembersStream(RealmModel realm, RoleModel role, Integer first, Integer max) { return Stream.empty(); }
    @Override public Stream<UserModel> searchForUserByUserAttributeStream(RealmModel realm, String attrName, String attrValue) { return Stream.empty(); }
    @Override public void close() {}

    @Override
    public java.util.List<UserModel> searchForUserByUserAttribute(
            String attrName,
            String attrValue,
            RealmModel realm) {
        return searchForUserByUserAttributeStream(realm, attrName, attrValue)
                .toList();
    }

    private UserModel toAdapter(RealmModel realm, HuesUserEntity user) {
        return new HuesUserAdapter(session, realm, model, user);
    }
}
