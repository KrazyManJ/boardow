package cz.mendelu.boardow_backend;

import io.restassured.RestAssured;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.SpringExtension;


@ActiveProfiles("test")
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Sql(value = "/test-data/cleanup.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(value = "/test-data/init.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)

public abstract class BaseIntegrationTest {

    @LocalServerPort
    private int port;

    @Value("${keycloak.client-id}")
    private String clientId;

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}/protocol/openid-connect/token")
    private String tokenUri;

    @Value("${keycloak.keycloak-client-secret}")
    private String clientSecret;

    private void assertClientSecretPresent() {
        if (clientSecret == null || clientSecret.isBlank()) {
            throw new IllegalStateException("KEYCLOAK_CLIENT_SECRET is empty. Set it as environment variable when running integration tests.");
        }
    }

    @BeforeEach
    public void setupRestAssured() {
        assertClientSecretPresent();
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port;
    }

    protected String login(String username, String password) {
        var response = given()
                .noFilters()
                .contentType(ContentType.URLENC)
                .formParam("username", username)
                .formParam("password", password)
                .formParam("grant_type", "password")
                .formParam("client_id", clientId)
                .formParam("client_secret", clientSecret)
                .when()
                .post(tokenUri);

        if (response.statusCode() != 200) {
            String body = response.asString();
            throw new IllegalStateException(
                    "Keycloak token request failed. HTTP=" + response.statusCode() + ", body=" + body + ", clientId=" + clientId + ", username=" + username
            );
        }

        return response.then().extract().path("access_token");
    }

    @BeforeEach
    public void setup() {
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port;
        RestAssured.filters(new ResponseLoggingFilter());
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    private RequestSpecification givenWithAuthHeader(String accessToken) {
        return RestAssured.given().auth().oauth2(accessToken);
    }

    public RequestSpecification givenUser() {
        return givenWithAuthHeader(login("user", "test"));
    }

    public RequestSpecification givenAdmin() {
        return givenWithAuthHeader(login("admin", "admin"));
    }

    public RequestSpecification given() {
        return RestAssured.given();
    }
}
