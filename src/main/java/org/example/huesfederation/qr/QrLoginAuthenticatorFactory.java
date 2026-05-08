package org.example.huesfederation.qr;

import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticatorFactory;
import org.keycloak.models.AuthenticationExecutionModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;

import java.util.Collections;
import java.util.List;

public class QrLoginAuthenticatorFactory implements AuthenticatorFactory {

    public static final String PROVIDER_ID = "qr-login-authenticator";

    /**
     * Singleton is safe because QrLoginAuthenticator is completely stateless —
     * all mutable state lives inside AuthenticationSessionModel, not in the
     * authenticator instance itself. If you ever add instance fields to
     * QrLoginAuthenticator, switch create() to return new instances instead.
     */
    private static final QrLoginAuthenticator SINGLETON = new QrLoginAuthenticator();

    @Override
    public String getDisplayType() {
        return "Hue-S QR Code Login";
    }

    @Override
    public String getReferenceCategory() {
        return "qr-login";
    }

    @Override
    public boolean isConfigurable() {
        return false;
    }

    @Override
    public AuthenticationExecutionModel.Requirement[] getRequirementChoices() {
        return new AuthenticationExecutionModel.Requirement[]{
                AuthenticationExecutionModel.Requirement.ALTERNATIVE,
                AuthenticationExecutionModel.Requirement.REQUIRED,
                AuthenticationExecutionModel.Requirement.DISABLED
        };
    }

    @Override
    public boolean isUserSetupAllowed() {
        return false;
    }

    @Override
    public String getHelpText() {
        return "Displays a QR Code for Hue-S Mobile App to scan and authorize the login session.";
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return Collections.emptyList();
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return SINGLETON;
    }

    @Override
    public void init(Config.Scope config) {
        // No configuration needed.
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
        // No post-initialization needed.
    }

    @Override
    public void close() {
        // No resources to release.
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }
}