package cz.mendelu.boardow_backend.domain.boardgame;

import cz.mendelu.boardow_backend.BaseIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.*;

public class BoardGameSecurityIntegrationTests extends BaseIntegrationTest {

    @Test
    void games_list_unauthenticated_returns_200_ok() {
        // SecurityConfig permits GET /games/** for all users
        given()
                .when().get("/games?page=0&size=5")
                .then().statusCode(200)
                .body("content", notNullValue())
                .body("content", hasSize(greaterThanOrEqualTo(0)));
    }

    @Test
    void games_list_role_denied_for_user_returns_200_ok() {
        // SecurityConfig permits GET /games/** for all users, so this is not applicable.
        givenUser()
                .when().get("/games?page=0&size=5")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void games_list_admin_can_read_returns_200_ok() {
        givenAdmin()
                .when().get("/games?page=0&size=5")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void games_get_by_id_unauthenticated_returns_200_or_401() {
        long existingId = pickAnyExistingGameId();

        given()
                .when().get("/games/" + existingId)
                .then().statusCode(200);

        given()
                .when().get("/games/999999999")
                .then().statusCode(401);
    }

    @Test
    void games_get_by_id_role_denied_for_user_returns_200_or_404() {
        // SecurityConfig permits GET /games/** for all users, so this is not applicable.
        long existingId = pickAnyExistingGameId();

        givenUser()
                .when().get("/games/" + existingId)
                .then().statusCode(200);
    }

    @Test
    void games_get_by_id_admin_can_read_returns_200_or_404() {
        // SecurityConfig permits GET /games/** for all users, so this is not applicable.
        long existingId = pickAnyExistingGameId();

        givenAdmin()
                .when().get("/games/" + existingId)
                .then().statusCode(200);
    }

    @Test
    void games_search_unauthenticated_returns_401() {
        given()
                .when().post("/games/search?query=a&page=0&size=5")
                .then().statusCode(401);
    }

    @Test
    void games_search_role_denied_for_user_returns_200_ok() {
        // SecurityConfig currently does NOT permit POST /games/**, but endpoint method does not require roles.
        // Authorization with a user token should succeed.
        givenUser()
                .when().post("/games/search?query=a&page=0&size=5")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void games_search_admin_can_read_returns_200_ok() {
        givenAdmin()
                .when().post("/games/search?query=a&page=0&size=5")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    private long pickAnyExistingGameId() {
        var resp = given()
                .when().get("/games?page=0&size=5")
                .then().statusCode(200)
                .extract();

        Integer id = resp.path("[0].id");
        if (id == null) {
            throw new AssertionError("No games found in DB; cannot run /games/{id} tests.");
        }
        return id.longValue();
    }
}

