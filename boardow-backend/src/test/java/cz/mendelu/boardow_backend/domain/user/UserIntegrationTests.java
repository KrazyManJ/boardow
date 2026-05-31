package cz.mendelu.boardow_backend.domain.user;

import cz.mendelu.boardow_backend.BaseIntegrationTest;
import org.junit.jupiter.api.Test;
import static org.hamcrest.Matchers.*;

public class UserIntegrationTests extends BaseIntegrationTest {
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
}
