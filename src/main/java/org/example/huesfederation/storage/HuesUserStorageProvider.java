package org.example.huesfederation.storage;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;
import org.example.huesfederation.jpa.entities.HuesUserEntity;
import org.example.huesfederation.storage.model.HuesUserAdapter;
import org.jboss.logging.Logger;
import org.keycloak.component.ComponentModel;
import org.keycloak.connections.jpa.JpaConnectionProvider;
import org.keycloak.credential.CredentialInput;
import org.keycloak.credential.CredentialInputValidator;
import org.keycloak.models.GroupModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.credential.PasswordCredentialModel;
import org.keycloak.storage.StorageId;
import org.keycloak.storage.UserStorageProvider;
import org.keycloak.storage.user.UserLookupProvider;
import org.keycloak.storage.user.UserQueryProvider;
import org.keycloak.storage.user.UserRegistrationProvider;
import org.keycloak.models.cache.CachedUserModel;
import org.keycloak.models.cache.OnUserCache;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * High-performance JPA User Storage Provider for Hues Federation.
 * Optimized for scalability with efficient pagination and load graphs.
 */
public class HuesUserStorageProvider implements 
        UserStorageProvider, 
        UserLookupProvider, 
        UserQueryProvider, 
        UserRegistrationProvider,
        CredentialInputValidator,
        OnUserCache {

    private static final Logger logger = Logger.getLogger(HuesUserStorageProvider.class);
    private static final String HINT_LOAD_GRAPH = "jakarta.persistence.loadgraph";

    private final KeycloakSession session;
    private final ComponentModel model;
    private final EntityManager em;

    public HuesUserStorageProvider(KeycloakSession session, ComponentModel model) {
        this.session = session;
        this.model = model;
        this.em = session.getProvider(JpaConnectionProvider.class).getEntityManager();
    }

    @Override
    public UserModel getUserByUsername(RealmModel realm, String username) {
        if (username == null || username.isBlank()) return null;

        logger.debugf("Fetching user by username in realm: %s", realm.getName());
        try {
            return em.createQuery("SELECT u FROM HuesUserEntity u WHERE u.username = :username", HuesUserEntity.class)
                    .setParameter("username", username)
                    .setHint(HINT_LOAD_GRAPH, em.getEntityGraph(HuesUserEntity.GRAPH_USER_WITH_ADDRESSES))
                    .getResultStream()
                    .findFirst()
                    .map(user -> toAdapter(realm, user))
                    .orElse(null);
        } catch (PersistenceException e) {
            logger.error("Failed to fetch user by username", e);
            throw new IllegalStateException("User lookup by username failed", e);
        }
    }

    @Override
    public UserModel getUserByEmail(RealmModel realm, String email) {
        if (email == null || email.isBlank()) return null;

        logger.debug("Fetching user by email");
        try {
            return em.createNamedQuery(HuesUserEntity.QUERY_GET_BY_EMAIL, HuesUserEntity.class)
                    .setParameter("email", email)
                    .setHint(HINT_LOAD_GRAPH, em.getEntityGraph(HuesUserEntity.GRAPH_USER_WITH_ADDRESSES))
                    .getResultStream()
                    .findFirst()
                    .map(user -> toAdapter(realm, user))
                    .orElse(null);
        } catch (PersistenceException e) {
            logger.error("Failed to fetch user by email", e);
            throw new IllegalStateException("User lookup by email failed", e);
        }
    }

    @Override
    public UserModel getUserById(RealmModel realm, String id) {
        String externalId = StorageId.externalId(id);
        if (externalId == null) return null;
        return getUserByUsername(realm, externalId);
    }

    @Override
    public int getUsersCount(RealmModel realm) {
        try {
            return em.createNamedQuery(HuesUserEntity.QUERY_GET_COUNT, Long.class)
                    .getSingleResult()
                    .intValue();
        } catch (PersistenceException e) {
            logger.error("Failed to get users count", e);
            throw new IllegalStateException("User count query failed", e);
        }
    }

    @Override
    public Stream<UserModel> searchForUserStream(RealmModel realm, Map<String, String> params, Integer first, Integer max) {
        String term = resolveSearchTerm(params);
        logger.debugf("Searching users with term: %s, first: %s, max: %s", term, first, max);

        try {
            TypedQuery<String> idQuery;
            if (term == null) {
                idQuery = em.createQuery("SELECT u.username FROM HuesUserEntity u ORDER BY u.username", String.class);
            } else {
                idQuery = em.createQuery("""
                    SELECT u.username FROM HuesUserEntity u 
                    WHERE lower(u.username) LIKE lower(:search) 
                       OR lower(u.email) LIKE lower(:search) 
                       OR lower(u.name) LIKE lower(:search) 
                    ORDER BY u.username
                    """, String.class)
                    .setParameter("search", "%" + term + "%");
            }

            if (first != null && first >= 0) idQuery.setFirstResult(first);
            if (max != null && max > 0) idQuery.setMaxResults(max);

            List<String> usernames = idQuery.getResultList();
            if (usernames.isEmpty()) return Stream.empty();

            return em.createQuery("SELECT u FROM HuesUserEntity u WHERE u.username IN :usernames ORDER BY u.username", HuesUserEntity.class)
                    .setParameter("usernames", usernames)
                    .setHint(HINT_LOAD_GRAPH, em.getEntityGraph(HuesUserEntity.GRAPH_USER_WITH_ADDRESSES))
                    .getResultStream()
                    .map(user -> toAdapter(realm, user));
        } catch (PersistenceException e) {
            logger.error("Failed to search users", e);
            throw new IllegalStateException("User search query failed", e);
        }
    }

    @Override
    public UserModel addUser(RealmModel realm, String username) {
        logger.infof("Adding new user %s to Hues Federation", username);
        HuesUserEntity entity = new HuesUserEntity();
        entity.setUsername(username);
        entity.setEnabled(true);
        
        try {
            em.persist(entity);
            return toAdapter(realm, entity);
        } catch (PersistenceException e) {
            logger.error("Failed to create user in Hues JPA", e);
            throw new IllegalStateException("User creation failed", e);
        }
    }

    @Override
    public boolean removeUser(RealmModel realm, UserModel user) {
        String externalId = StorageId.externalId(user.getId());
        logger.infof("Removing user %s from Hues Federation", externalId);
        
        try {
            HuesUserEntity entity = em.find(HuesUserEntity.class, externalId);
            if (entity != null) {
                em.remove(entity);
                return true;
            }
            return false;
        } catch (PersistenceException e) {
            logger.error("Failed to remove user from Hues JPA", e);
            return false;
        }
    }

    @Override
    public boolean supportsCredentialType(String credentialType) {
        return PasswordCredentialModel.TYPE.equals(credentialType);
    }

    @Override
    public boolean isConfiguredFor(RealmModel realm, UserModel user, String credentialType) {
        if (!supportsCredentialType(credentialType)) {
            return false;
        }

        HuesUserEntity entity = findEntityByUser(user);
        return entity != null && entity.getPasswordHash() != null && !entity.getPasswordHash().isBlank();
    }

    @Override
    public boolean isValid(RealmModel realm, UserModel user, CredentialInput input) {
        if (input == null || !supportsCredentialType(input.getType())) {
            return false;
        }

        HuesUserEntity entity = findEntityByUser(user);
        if (entity == null || !entity.isEnabled()) {
            return false;
        }

        return HuesPasswordVerifier.verify(input.getChallengeResponse(), entity.getPasswordHash());
    }

    @Override
    public Stream<UserModel> getGroupMembersStream(RealmModel realm, GroupModel group, Integer first, Integer max) {
        return Stream.empty();
    }

    @Override
    public Stream<UserModel> searchForUserByUserAttributeStream(RealmModel realm, String attrName, String attrValue) {
        if (org.example.huesfederation.vneid.VNeIDIdentityProvider.VNEID_CCCD.equals(attrName)) {
            logger.debugf("Searching user by CCCD: %s", attrValue);
            try {
                return em.createQuery("SELECT u FROM HuesUserEntity u WHERE u.citizenId = :cccd", HuesUserEntity.class)
                        .setParameter("cccd", attrValue)
                        .setHint(HINT_LOAD_GRAPH, em.getEntityGraph(HuesUserEntity.GRAPH_USER_WITH_ADDRESSES))
                        .getResultStream()
                        .map(user -> toAdapter(realm, user));
            } catch (PersistenceException e) {
                logger.error("Failed to search user by CCCD", e);
                return Stream.empty();
            }
        }
        return Stream.empty();
    }

    @Override
    public void onCache(RealmModel realm, CachedUserModel user, UserModel delegate) {
        // Preload attributes to avoid lazy-loading issues when caching the user
        Map<String, List<String>> attrs = delegate.getAttributes();
        if (attrs != null) {
            attrs.forEach(user::setAttribute);
        }
    }

    @Override
    public void close() {
        // EntityManager lifecycle is handled by Keycloak's JpaConnectionProvider; do not close it here
    }

    private String resolveSearchTerm(Map<String, String> params) {
        if (params == null || params.isEmpty()) return null;
        
        String term = params.getOrDefault(UserModel.SEARCH, 
                      params.getOrDefault(UserModel.USERNAME, 
                      params.get(UserModel.EMAIL)));

        if (term == null || term.isBlank() || "*".equals(term)) return null;
        return term.trim();
    }

    private UserModel toAdapter(RealmModel realm, HuesUserEntity user) {
        return new HuesUserAdapter(session, realm, model, user);
    }

    private HuesUserEntity findEntityByUser(UserModel user) {
        if (user == null) {
            return null;
        }

        String externalId = StorageId.externalId(user.getId());
        if (externalId == null || externalId.isBlank()) {
            externalId = user.getUsername();
        }

        if (externalId == null || externalId.isBlank()) {
            return null;
        }

        try {
            return em.find(HuesUserEntity.class, externalId);
        } catch (PersistenceException e) {
            logger.error("Failed to fetch Hues user credential data", e);
            return null;
        }
    }
}
