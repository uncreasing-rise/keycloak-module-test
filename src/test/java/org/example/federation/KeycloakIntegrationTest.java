package org.example.federation;

import io.restassured.RestAssured;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.notNullValue;
import org.jboss.logging.Logger;

public class KeycloakIntegrationTest {
    private static final Logger logger = Logger.getLogger(KeycloakIntegrationTest.class);
    @BeforeAll
    static void setup() {
        String baseUri = getenvOrProperty("KEYCLOAK_BASE_URI", "http://localhost");
        String portStr = getenvOrProperty("KEYCLOAK_PORT", "8081");
        RestAssured.baseURI = baseUri;
        try { RestAssured.port = Integer.parseInt(portStr); } catch (NumberFormatException ignored) { RestAssured.port = 8081; }
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    @Test
    @DisplayName("Kiểm tra luồng đăng nhập của người dùng từ hệ thống bên ngoài")
    void testFullFlow() {
        logger.info(">>> Đang bắt đầu gửi yêu cầu xác thực tới Keycloak...");

        String username = getenvOrProperty("KEYCLOAK_TEST_USERNAME", "devtest");
        String password = getenvOrProperty("KEYCLOAK_TEST_PASSWORD", null);
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("KEYCLOAK_TEST_PASSWORD must be provided for integration tests");
        }
        given()
                .contentType(ContentType.URLENC) // Tương đương "application/x-www-form-urlencoded"
                .formParam("grant_type", "password")
                .formParam("client_id", "test-client")
                .formParam("username", username)
                .formParam("password", password)
                .when()
                .post("/realms/test-realm/protocol/openid-connect/token")
                .then()
                .log().ifValidationFails(LogDetail.ALL) // Hiện log chi tiết nếu lỗi (400, 401...)
                .statusCode(200)
                .body("access_token", notNullValue())
                .body("expires_in", notNullValue());

        logger.info(">>> SUCCESS: Luồng Federation đã thông qua Adapter và xác thực thành công!");
    }

    private static String getenvOrProperty(String key, String defaultVal) {
        String v = System.getProperty(key);
        if (v == null || v.isBlank()) v = System.getenv(key);
        return (v == null || v.isBlank()) ? defaultVal : v;
    }
}
