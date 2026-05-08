package org.example.federation;

import org.keycloak.component.ComponentModel;
import org.keycloak.credential.CredentialInput;
import org.keycloak.credential.CredentialInputValidator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.storage.StorageId;
import org.keycloak.storage.UserStorageProvider;
import org.keycloak.storage.user.UserLookupProvider;

public class CustomUserStorageProvider implements UserStorageProvider, UserLookupProvider, CredentialInputValidator {
    protected KeycloakSession session;
    protected ComponentModel model;
    protected ExternalUserRepository repository;

    public CustomUserStorageProvider(KeycloakSession session, ComponentModel model) {
        this.session = session;
        this.model = model;
        this.repository = new ExternalUserRepository();
    }

    @Override
    public UserModel getUserByUsername(RealmModel realm, String username) {
        ExternalUser user = repository.findByUsername(username);
        if (user != null) {
            return new UserAdapter(session, realm, model, user.getUsername(), user.getEmail());
        }
        return null;
    }

    @Override
    public UserModel getUserById(RealmModel realm, String id) {
        String externalId = StorageId.externalId(id);
        return getUserByUsername(realm, externalId);
    }

    @Override
    public UserModel getUserByEmail(RealmModel realm, String email) {
        ExternalUser user = repository.findByEmail(email);
        return user != null ? new UserAdapter(session, realm, model, user.getUsername(), user.getEmail()) : null;
    }

    @Override
    public boolean supportsCredentialType(String credentialType) {
        return "password".equals(credentialType);
    }

    @Override
    public boolean isConfiguredFor(RealmModel realm, UserModel user, String credentialType) {
        return supportsCredentialType(credentialType);
    }

    @Override
    public boolean isValid(RealmModel realm, UserModel user, CredentialInput input) {
        if (!supportsCredentialType(input.getType())) return false;
        return repository.verifyPassword(user.getUsername(), input.getChallengeResponse());
    }

    @Override
    public void close() {}
}
