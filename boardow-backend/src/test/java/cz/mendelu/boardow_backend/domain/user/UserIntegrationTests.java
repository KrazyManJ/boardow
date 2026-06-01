package cz.mendelu.boardow_backend.domain.user;

import cz.mendelu.boardow_backend.BaseIntegrationTest;
import cz.mendelu.boardow_backend.domain.user.dto.AddressInfo;
import cz.mendelu.boardow_backend.domain.user.dto.UserAccountRequest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import static org.hamcrest.Matchers.*;

public class UserIntegrationTests extends BaseIntegrationTest {

    private UserAccountRequest userAccountRequest = UserAccountRequest.builder()
            .firstName("Username")
            .lastName("User lastname")
            .phoneNumber("+420123456789")
            .address(
                    AddressInfo.builder()
                            .city("Brno")
                            .street("abc")
                            .streetNumber(123)
                            .zipCode("60200")
                            .build()
            )
            .build();

    @Test
    public void no_login_user_info_returns_unauthorized() {
        given()
                .when()
                .get("/users/me")
                .then()
                .statusCode(401);
    }

    @Test
    public void user_returns_ok_user_info_with_false_admin() {
        givenUser()
        .when()
                .get("/users/me")
                .then()
                .statusCode(200)
                .body("isAdmin", equalTo(false))
        ;
    }

    @Test
    public void admin_returns_ok_user_info_with_true_admin() {
        givenAdmin()
                .when()
                .get("/users/me")
                .then()
                .statusCode(200)
                .body("isAdmin", equalTo(true))
        ;
    }

    @Test
    public void user_update_profile_changes_profile() {
        givenUser()
            .when()
                .get("/users/me")
            .then()
                .statusCode(200)
                .body("firstName", equalTo(null))
                .body("lastName", equalTo(null))
                .body("phoneNumber", equalTo(null))
                .body("address", equalTo(null))
                .body("personalDataFilled", equalTo(false))
        ;

        givenUser()
                .contentType(ContentType.JSON)
                .body(userAccountRequest)
            .when()
                .put("/users/me")
            .then()
                .statusCode(200)
                .body("firstName", equalTo(userAccountRequest.getFirstName()));

        givenUser()
            .when()
                .get("/users/me")
            .then()
                .statusCode(200)
                .body("firstName", equalTo(userAccountRequest.getFirstName()))
                .body("lastName", equalTo(userAccountRequest.getLastName()))
                .body("phoneNumber", equalTo(userAccountRequest.getPhoneNumber()))
                .body("address.street", equalTo(userAccountRequest.getAddress().getStreet()))
                .body("address.city", equalTo(userAccountRequest.getAddress().getCity()))
                .body("address.streetNumber", equalTo(userAccountRequest.getAddress().getStreetNumber()))
                .body("address.zipCode", equalTo(userAccountRequest.getAddress().getZipCode()))
                .body("personalDataFilled", equalTo(true))
        ;
    }

    @Test
    public void user_update_with_no_logged_user_returns_unauthorized() {
        given()
                .contentType(ContentType.JSON)
                .body(userAccountRequest)
            .when()
                .put("/users/me")
            .then()
                .statusCode(401);
    }

    @Test
    public void user_update_with_invalid_body_returns_bad_request() {
        givenUser()
        .contentType(ContentType.JSON)
                .body(new Object())
                .when()
                .put("/users/me")
                .then()
                .statusCode(400);
    }
}
