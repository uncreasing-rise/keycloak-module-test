package org.example.huesfederation.provider;

import jakarta.persistence.EntityManager;
import org.example.huesfederation.entity.HuesUserEntity;
import org.example.huesfederation.model.HuesUserAdapter;
import org.keycloak.component.ComponentModel;
import org.keycloak.connections.jpa.JpaConnectionProvider;
import org.keycloak.models.GroupModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.storage.StorageId;
import org.keycloak.storage.UserStorageProvider;
import org.keycloak.storage.user.UserLookupProvider;
import org.keycloak.storage.user.UserQueryProvider;

import org.keycloak.models.cache.CachedUserModel;
import org.keycloak.models.cache.OnUserCache;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class HuesUserStorageProvider
        implements UserStorageProvider,
        UserLookupProvider,
        UserQueryProvider,
        OnUserCache {

    private final KeycloakSession session;
    private final ComponentModel model;
    private final EntityManager em;

    public HuesUserStorageProvider(
            KeycloakSession session,
            ComponentModel model
    ) {
        this.session = session;
        this.model = model;
        this.em = session
                .getProvider(JpaConnectionProvider.class)
                .getEntityManager();
    }

    @Override
    public UserModel getUserByUsername(
            RealmModel realm,
            String username
    ) {

        if (username == null || username.isBlank()) {
            return null;
        }

        return em.createQuery("""
                SELECT u
                FROM HuesUserEntity u
                WHERE u.username = :username
                """, HuesUserEntity.class)
                .setParameter("username", username)
                .setHint("jakarta.persistence.loadgraph", em.getEntityGraph(HuesUserEntity.GRAPH_USER_WITH_ADDRESSES))
                .setMaxResults(1)
                .getResultStream()
                .findFirst()
                .map(user -> toAdapter(realm, user))
                .orElse(null);
    }

    @Override
    public UserModel getUserByEmail(
            RealmModel realm,
            String email
    ) {

        if (email == null || email.isBlank()) {
            return null;
        }

        return em.createQuery("""
                SELECT u
                FROM HuesUserEntity u
                WHERE u.email = :email
                """, HuesUserEntity.class)
                .setParameter("email", email)
                .setHint("jakarta.persistence.loadgraph", em.getEntityGraph(HuesUserEntity.GRAPH_USER_WITH_ADDRESSES))
                .setMaxResults(1)
                .getResultStream()
                .findFirst()
                .map(user -> toAdapter(realm, user))
                .orElse(null);
    }

    @Override
    public UserModel getUserById(
            RealmModel realm,
            String id
    ) {

        String externalId = StorageId.externalId(id);

        if (externalId == null || externalId.isBlank()) {
            return null;
        }

        return em.createQuery("""
                SELECT u
                FROM HuesUserEntity u
                WHERE u.username = :username
                """, HuesUserEntity.class)
                .setParameter("username", externalId)
                .setHint("jakarta.persistence.loadgraph", em.getEntityGraph(HuesUserEntity.GRAPH_USER_WITH_ADDRESSES))
                .setMaxResults(1)
                .getResultStream()
                .findFirst()
                .map(user -> toAdapter(realm, user))
                .orElse(null);
    }

    @Override
    public int getUsersCount(
            RealmModel realm
    ) {

        return em.createQuery("""
                SELECT COUNT(u)
                FROM HuesUserEntity u
                """, Long.class)
                .getSingleResult()
                .intValue();
    }

    @Override
    public Stream<UserModel> searchForUserStream(
            RealmModel realm,
            Map<String, String> params,
            Integer first,
            Integer max
    ) {

        String term = resolveSearchTerm(params);

        var idQuery = term == null
                ? em.createQuery("""
                    SELECT u.username
                    FROM HuesUserEntity u
                    ORDER BY u.username
                    """, String.class)
                : em.createQuery("""
                    SELECT u.username
                    FROM HuesUserEntity u
                    WHERE lower(u.username) LIKE lower(:search)
                       OR lower(u.email) LIKE lower(:search)
                       OR lower(u.name) LIKE lower(:search)
                    ORDER BY u.username
                    """, String.class)
                  .setParameter("search", "%" + term + "%");

        if (first != null && first >= 0) {
            idQuery.setFirstResult(first);
        }

        if (max != null && max > 0) {
            idQuery.setMaxResults(max);
        }

        List<String> usernames = idQuery.getResultList();

        if (usernames.isEmpty()) {
            return Stream.empty();
        }

        return em.createQuery("""
                SELECT u
                FROM HuesUserEntity u
                WHERE u.username IN :usernames
                ORDER BY u.username
                """, HuesUserEntity.class)
                .setParameter("usernames", usernames)
                .setHint("jakarta.persistence.loadgraph", em.getEntityGraph(HuesUserEntity.GRAPH_USER_WITH_ADDRESSES))
                .getResultStream()
                .map(user -> toAdapter(realm, user));
    }

    @Override
    public Stream<UserModel> getGroupMembersStream(
            RealmModel realm,
            GroupModel group,
            Integer first,
            Integer max
    ) {
        return Stream.empty();
    }

    @Override
    public Stream<UserModel> searchForUserByUserAttributeStream(
            RealmModel realm,
            String attrName,
            String attrValue
    ) {
        return Stream.empty();
    }

    @Override
    public void onCache(RealmModel realm, CachedUserModel user, UserModel delegate) {
        // Force loading of attributes so they are stored in Keycloak's Infinispan cache
        // This avoids later DB calls for attributes when the user is served from cache.
        Map<String, List<String>> attrs = delegate.getAttributes();
        if (attrs != null) {
            attrs.forEach(user::setAttribute);
        }
    }

    @Override
    public void close() {
    }

    private String resolveSearchTerm(
            Map<String, String> params
    ) {

        if (params == null || params.isEmpty()) {
            return null;
        }

        return Stream.of(
                        params.get(UserModel.SEARCH),
                        params.get(UserModel.USERNAME),
                        params.get(UserModel.EMAIL)
                )
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .filter(value -> !"*".equals(value))
                .findFirst()
                .orElse(null);
    }

    private UserModel toAdapter(
            RealmModel realm,
            HuesUserEntity user
    ) {
        return new HuesUserAdapter(
                session,
                realm,
                model,
                user
        );
    }
}