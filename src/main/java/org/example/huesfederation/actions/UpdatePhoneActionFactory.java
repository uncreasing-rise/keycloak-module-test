package org.example.huesfederation.actions;

import org.keycloak.Config;
import org.keycloak.authentication.RequiredActionFactory;
import org.keycloak.authentication.RequiredActionProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;

public class UpdatePhoneActionFactory implements RequiredActionFactory {

    @Override
    public String getDisplayText() {
        return "Hues Update Phone";
    }

    @Override
    public RequiredActionProvider create(KeycloakSession session) {
        return new UpdatePhoneAction();
    }

    @Override
    public void init(Config.Scope config) {
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
    }

    @Override
    public void close() {
    }

    @Override
    public String getId() {
        return UpdatePhoneAction.PROVIDER_ID;
    }
}
