package org.example.huesfederation.vneid;

import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticatorFactory;
import org.keycloak.models.AuthenticationExecutionModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;

import java.util.Collections;
import java.util.List;

/**
 * Factory that registers {@link VNeIDAccountLinkingAuthenticator} as a
 * Keycloak SPI provider.
 *
 * <p>The authenticator is stateless, so a single shared instance is safe
 * and avoids unnecessary object allocation per session.
 */
public class VNeIDAccountLinkingAuthenticatorFactory implements AuthenticatorFactory {

    public static final String PROVIDER_ID       = "vneid-account-linking";
    public static final String REFERENCE_CATEGORY = "vneid";

    /**
     * Singleton is safe because {@link VNeIDAccountLinkingAuthenticator}
     * holds no mutable instance fields — all state lives on the
     * {@link org.keycloak.authentication.AuthenticationFlowContext}.
     */
    private static final VNeIDAccountLinkingAuthenticator INSTANCE =
            new VNeIDAccountLinkingAuthenticator();

    // -------------------------------------------------------------------------
    // AuthenticatorFactory contract
    // -------------------------------------------------------------------------

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getDisplayType() {
        return "VNeID Automated Account Linking";
    }

    @Override
    public String getReferenceCategory() {
        // Custom category — avoids collision with Keycloak built-in
        // "identity-provider-redirector" and keeps admin UI grouping accurate.
        return REFERENCE_CATEGORY;
    }

    @Override
    public String getHelpText() {
        return "Automatically links an incoming VNeID identity to an existing "
                + "Hue-S account via CCCD mapping. If no match is found, "
                + "continues to the registration flow.";
    }

    @Override
    public AuthenticationExecutionModel.Requirement[] getRequirementChoices() {
        // ALTERNATIVE is intentionally excluded: this step must either run
        // fully or be disabled entirely. Allowing optional/partial execution
        // risks silently skipping account linking and creating duplicate users.
        return new AuthenticationExecutionModel.Requirement[] {
                AuthenticationExecutionModel.Requirement.REQUIRED,
                AuthenticationExecutionModel.Requirement.DISABLED
        };
    }

    @Override
    public boolean isConfigurable() {
        return false;
    }

    @Override
    public boolean isUserSetupAllowed() {
        return false;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return Collections.emptyList();
    }

    // -------------------------------------------------------------------------
    // Provider contract
    // -------------------------------------------------------------------------

    @Override
    public Authenticator create(KeycloakSession session) {
        return INSTANCE;
    }

    @Override
    public void init(Config.Scope config) {
        // No configuration to read.
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
        // No cross-provider wiring needed.
    }

    @Override
    public void close() {
        // No resources to release.
    }
}