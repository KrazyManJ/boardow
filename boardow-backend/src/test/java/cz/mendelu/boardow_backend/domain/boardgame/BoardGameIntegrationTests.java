package cz.mendelu.boardow_backend.domain.boardgame;

import cz.mendelu.boardow_backend.BaseIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.*;

public class BoardGameIntegrationTests extends BaseIntegrationTest {

    @Test
    void games_list_unauthenticated_returns_ok() {
        given()
                .when().get("/games?page=0&size=5")
                .then().statusCode(200)
                .body("content", notNullValue())
                .body("content", hasSize(greaterThanOrEqualTo(0)));
    }

    @Test
    void games_list_user_can_read() {
        givenUser()
                .when().get("/games?page=0&size=5")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void games_list_admin_can_read() {
        givenAdmin()
                .when().get("/games?page=0&size=5")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void games_get_by_id_unauthenticated_returns_ok_or_401() {
        long existingId = pickAnyExistingGameId();
        given()
                .when().get("/games/" + existingId)
                .then().statusCode(200);

        given()
                .when().get("/games/999999999")
                .then().statusCode(401);
    }

    @Test
    void games_get_by_id_user_can_read() {
        long existingId = pickAnyExistingGameId();
        givenUser()
                .when().get("/games/" + existingId)
                .then().statusCode(200);
    }

    @Test
    void games_get_by_id_admin_can_read() {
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
    void games_search_user_can_read() {
        givenUser()
                .when().post("/games/search?query=a&page=0&size=5")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void games_search_admin_can_read() {
        givenAdmin()
                .when().post("/games/search?query=a&page=0&size=5")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    /**
     * Helper: finds an existing board game id using a public endpoint.
     * Uses REST Assured directly only via helpers from BaseIntegrationTest.
     */
    private static Long cachedGameId = null;
    private long pickAnyExistingGameId() {

        if (cachedGameId != null) {
            return cachedGameId;
        }

        var resp = given()
                .when().get("/games?page=0&size=5")
                .then().statusCode(200)
                .log().body()
                .extract();

        Integer id = resp.path("[0].id");
        if (id == null) {
            // In case response is an array (unlikely), fail fast.
            throw new AssertionError("No games found in DB; cannot run /games/{id} tests.");
        }
        cachedGameId = id.longValue();
        return cachedGameId;
    }
}

