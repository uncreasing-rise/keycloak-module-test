package org.example.authenticator;

import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticatorFactory;
import org.keycloak.models.AuthenticationExecutionModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;

import java.util.List;
import java.util.Collections;

public class SecretAuthenticatorFactory implements AuthenticatorFactory {
    public static final String PROVIDER_ID = "secret-question-authenticator";

    @Override
    public String getDisplayType() { return "Secret Question Auth"; }

    @Override
    public String getReferenceCategory() { return "question"; }

    @Override
    public boolean isConfigurable() { return false; }

    @Override
    public AuthenticationExecutionModel.Requirement[] getRequirementChoices() {
        return new AuthenticationExecutionModel.Requirement[] {
                AuthenticationExecutionModel.Requirement.REQUIRED,
                AuthenticationExecutionModel.Requirement.DISABLED
        };
    }

    @Override
    public boolean isUserSetupAllowed() { return false; }

    @Override
    public String getHelpText() { return "Bắt buộc trả lời câu hỏi bí mật để login."; }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() { return Collections.emptyList(); }

    @Override
    public Authenticator create(KeycloakSession session) { return new SecretAuthenticator(); }

    @Override
    public void init(Config.Scope config) {}

    @Override
    public void postInit(KeycloakSessionFactory factory) {}

    @Override
    public void close() {}

    @Override
    public String getId() { return PROVIDER_ID; }
}