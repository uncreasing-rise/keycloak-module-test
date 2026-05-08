package org.example.huesfederation.events;

import org.jboss.logging.Logger;
import org.keycloak.events.Event;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.admin.AdminEvent;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.UserModel;
import org.example.huesfederation.vneid.VNeIDIdentityProvider;

public class HuesEventListenerProvider implements EventListenerProvider {

    private static final Logger logger = Logger.getLogger(HuesEventListenerProvider.class);
    private final KeycloakSession session;

    public HuesEventListenerProvider(KeycloakSession session) {
        this.session = session;
    }

    @Override
    public void onEvent(Event event) {
        // Log important user events, especially VNeID logins
        if (event.getType().toString().startsWith("LOGIN")) {
            String identityProvider = event.getDetails().get("identity_provider");
            
            if ("vneid-oidc".equals(identityProvider)) {
                String userId = event.getUserId();
                UserModel user = session.users().getUserById(session.getContext().getRealm(), userId);
                if (user != null) {
                    String cccd = user.getFirstAttribute(VNeIDIdentityProvider.VNEID_CCCD);
                    logger.infof("VNeID Login Success: User %s (CCCD: %s) logged in from IP %s", 
                        user.getUsername(), cccd, event.getIpAddress());
                }
            } else if (logger.isDebugEnabled()) {
                logger.debugf("Standard Login: User %s logged in from IP %s", 
                    event.getUserId(), event.getIpAddress());
            }
        }

        if (event.getError() != null) {
            logger.warnf("Auth Error: %s for user %s from IP %s", 
                event.getError(), event.getUserId(), event.getIpAddress());
        }
    }

    @Override
    public void onEvent(AdminEvent event, boolean includeRepresentation) {
        // Log administrative changes to users or roles
        logger.infof("Admin Event: %s on resource %s", event.getOperationType(), event.getResourcePath());
    }

    @Override
    public void close() {
    }
}
