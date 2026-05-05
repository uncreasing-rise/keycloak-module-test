package org.example.federation;

import io.restassured.RestAssured;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.notNullValue;

public class KeycloakIntegrationTest {

    @BeforeAll
    static void setup() {
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = 8081;
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    @Test
    @DisplayName("Kiểm tra luồng đăng nhập của người dùng từ hệ thống bên ngoài")
    void testFullFlow() {
        System.out.println(">>> Đang bắt đầu gửi yêu cầu xác thực tới Keycloak...");

        given()
                .contentType(ContentType.URLENC) // Tương đương "application/x-www-form-urlencoded"
                .formParam("grant_type", "password")
                .formParam("client_id", "test-client")
                .formParam("username", "devtest")
                .formParam("password", "password123")
                .when()
                .post("/realms/test-realm/protocol/openid-connect/token")
                .then()
                .log().ifValidationFails(LogDetail.ALL) // Hiện log chi tiết nếu lỗi (400, 401...)
                .statusCode(200)
                .body("access_token", notNullValue())
                .body("expires_in", notNullValue());

        System.out.println(">>> SUCCESS: Luồng Federation đã thông qua Adapter và xác thực thành công!");
    }
}