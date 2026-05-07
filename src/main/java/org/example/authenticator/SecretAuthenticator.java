package org.example.authenticator;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;

public class SecretAuthenticator implements Authenticator {

    private static final Logger logger = Logger.getLogger(SecretAuthenticator.class);

    private static final String DEFAULT_QUESTION = "What is your favorite programming language?";
    private static final String DEFAULT_ANSWER = "java";

    private static String getenvOrProperty(String key, String defaultVal) {
        String v = System.getProperty(key);
        if (v == null || v.isBlank()) v = System.getenv(key);
        return (v == null || v.isBlank()) ? defaultVal : v;
    }

    private String question() {
        return getenvOrProperty("SECRET_QUESTION", DEFAULT_QUESTION);
    }

    private String expectedAnswer() {
        return getenvOrProperty("SECRET_ANSWER", DEFAULT_ANSWER);
    }

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        Response challenge = context.form()
                .setAttribute("question", question())
                .createForm("secret-question.ftl");
        context.challenge(challenge);
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
        String answer = formData.getFirst("answer");

        if (expectedAnswer().equalsIgnoreCase(answer == null ? "" : answer)) {
            context.success();
        } else {
            logger.debugf("Incorrect secret answer provided: %s", answer);
            Response challenge = context.form()
                    .setError("Wrong answer, please try again!")
                    .setAttribute("question", question())
                    .createForm("secret-question.ftl");
            context.failureChallenge(org.keycloak.authentication.AuthenticationFlowError.INVALID_CREDENTIALS, challenge);
        }
    }

    @Override
    public boolean requiresUser() { return true; }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) { return true; }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {}

    @Override
    public void close() {}
}
