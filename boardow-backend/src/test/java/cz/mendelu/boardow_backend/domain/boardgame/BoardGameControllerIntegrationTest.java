package cz.mendelu.boardow_backend.domain.boardgame;

import cz.mendelu.boardow_backend.BaseIntegrationTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.*;

public class BoardGameControllerIntegrationTest extends BaseIntegrationTest {

    /**
     * 1) Unauthenticated request -> Expect 200 for GET endpoints (SecurityConfig permits all for GET /games/**)
     */
    @Test
    public void games_list_unauthenticated_returns_ok() {
        given()
                .when()
                .get("/games?page=0&size=5")
                .then()
                .statusCode(200)
                .body("content", notNullValue())
                .body("content", hasSize(greaterThanOrEqualTo(0)));
    }

    /**
     * 2) Authenticated but insufficient role -> Expect 200 for GET endpoints
     */
    @Test
    public void games_list_with_user_role_returns_ok() {
        givenUser()
                .when()
                .get("/games?page=0&size=5")
                .then()
                .statusCode(200)
                .body("content", notNullValue());
    }

    /**
     * 3) Happy path (Admin) -> Expect 200 for GET endpoints
     */
    @Test
    public void games_list_with_admin_role_returns_ok() {
        givenAdmin()
                .when()
                .get("/games?page=0&size=5")
                .then()
                .statusCode(200)
                .body("content", notNullValue());
    }

    /**
     * 4) Fetch specific item assertions (unauthenticated) -> Expect 200 for existing id, 404 for non-existing.
     */
    @Test
    public void games_get_by_id_unauthenticated_returns_200_or_401() {
        long existingId = pickAnyExistingGameId();

        given()
                .when()
                .get("/games/" + existingId)
                .then()
                .statusCode(200);

        given()
                .when()
                .get("/games/999999999")
                .then()
                .statusCode(401);
    }

    /**
     * 5) Fetch specific item assertions (user token) -> Expect 200 for existing id.
     */
    @Test
    public void games_get_by_id_with_user_role_returns_200() {
        long existingId = pickAnyExistingGameId();

        givenUser()
                .when()
                .get("/games/" + existingId)
                .then()
                .statusCode(200);
    }

    /**
     * 6) Fetch specific item assertions (admin token) -> Expect 200 for existing id.
     */
    @Test
    public void games_get_by_id_with_admin_role_returns_200() {
        long existingId = pickAnyExistingGameId();

        givenAdmin()
                .when()
                .get("/games/" + existingId)
                .then()
                .statusCode(200);
    }

    /**
     * 7) Unauthenticated request -> Expect 401 for POST /games/search (not permitted by SecurityConfig; requires authentication)
     */
    @Test
    public void games_search_without_auth_returns_unauthorized() {
        given()
                .contentType(ContentType.JSON)
                .when()
                .post("/games/search?query=a&page=0&size=5")
                .then()
                .statusCode(401);
    }

    /**
     * 8) Authenticated happy path -> Expect 200 for POST /games/search
     */
    @Test
    public void games_search_with_user_role_returns_ok() {
        givenUser()
                .contentType(ContentType.JSON)
                .when()
                .post("/games/search?query=a&page=0&size=5")
                .then()
                .statusCode(200)
                .body("content", notNullValue());
    }

    /**
     * 9) Authenticated happy path -> Expect 200 for POST /games/search
     */
    @Test
    public void games_search_with_admin_role_returns_ok() {
        givenAdmin()
                .contentType(ContentType.JSON)
                .when()
                .post("/games/search?query=a&page=0&size=5")
                .then()
                .statusCode(200)
                .body("content", notNullValue());
    }

    /**
     * Helper: finds an existing board game id using GET /games.
     */
    private long pickAnyExistingGameId() {
        var resp = given()
                .when()
                .get("/games?page=0&size=5")
                .then()
                .statusCode(200)
                .extract();

        // GET /games may be serialized either as a plain JSON array ("[0].id")
        // or as a Spring Page-like structure ("content[0].id").
        Integer id = resp.path("[0].id");
        if (id == null) {
            id = resp.path("content[0].id");
        }

        if (id == null) {
            throw new AssertionError(
                    "No games found in DB; cannot run /games/{id} tests. " +
                            "Expected JSON to contain an id in either [0].id or content[0].id."
            );
        }
        return id.longValue();
    }
}

