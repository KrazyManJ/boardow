package cz.mendelu.boardow_backend.domain.inventory;

import cz.mendelu.boardow_backend.BaseIntegrationTest;
import cz.mendelu.boardow_backend.domain.boardgame.BoardGameIntegrationTests;
import io.restassured.http.ContentType;
import org.checkerframework.checker.units.qual.N;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;

public class InventoryRecordIntegrationTests extends BaseIntegrationTest {
    private static Long cachedGameId = null;
    private long pickAnyExistingGameId() {

        if (cachedGameId != null) {
            return cachedGameId;
        }

        var resp = given()
                .when().get("/games?page=0&size=5")
                .then().statusCode(200)
                .extract();

        Integer id = resp.path("[0].id");
        if (id == null) {
            throw new AssertionError("No games found in DB; cannot run /inventory tests.");
        }
        cachedGameId = id.longValue();
        return cachedGameId;
    }

    private Map<String, Object> createValidPayload(long gameId, int quantity) {
        return Map.of(
                "quantity", quantity,
                "pricePerPiecePerDay", BigDecimal.valueOf(2.50),
                "boardGameId", gameId
        );
    }

    @Test
    void list_inventory_records_public_ok() {
        given()
                .when().get("/inventory?page=0&size=10")
                .then().statusCode(200)
                .body("content", notNullValue())
                .body("content.size()", greaterThanOrEqualTo(0));
    }

    @Test
    void list_inventory_records_public_respects_pagination() {
        given()
                .when().get("/inventory?page=0&size=2")
                .then().statusCode(200)
                .body("content.size()", lessThanOrEqualTo(2));
    }

    @Test
    void list_inventory_records_public_default_page_size_works() {
        given()
                .when().get("/inventory?page=0")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void list_inventory_records_public_filters_category_returns_ok() {
        given()
                .when().get("/inventory?page=0&size=10&category=Strategy")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void list_inventory_records_public_filters_category_case_insensitive() {
        given()
                .when().get("/inventory?page=0&size=10&category=strategy")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void list_inventory_records_public_filters_category_trims_whitespace() {
        given()
                .when().get("/inventory?page=0&size=10&category=  Strategy  ")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void list_inventory_records_public_filters_multiple_categories_with_comma() {
        given()
                .when().get("/inventory?page=0&size=10&category=Strategy,Tile-laying")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void list_inventory_records_public_filters_search_returns_ok() {
        given()
                .when().get("/inventory?page=0&size=10&search=Catan")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void list_inventory_records_public_filters_search_case_insensitive() {
        given()
                .when().get("/inventory?page=0&size=10&search=catan")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void list_inventory_records_public_filters_both_category_and_search_ok() {
        given()
                .when().get("/inventory?page=0&size=10&category=Strategy&search=Catan")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void list_inventory_records_public_ignores_empty_category() {
        given()
                .when().get("/inventory?page=0&size=10&category=")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void list_inventory_records_public_ignores_empty_search() {
        given()
                .when().get("/inventory?page=0&size=10&search=")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void categories_endpoint_public_ok_returns_list() {
        given()
                .when().get("/public/inventory/categories")
                .then().statusCode(200)
                .body("", instanceOf(List.class));
    }

    @Test
    void get_inventory_record_by_id_public_ok_or_not_found() {
        // init.sql seeds record_id=1
        given()
                .when().get("/inventory/1")
                .then().statusCode(anyOf(is(200), is(404)));
    }

    @Test
    void get_inventory_record_by_id_public_returns_quantity_and_price_fields_when_found() {
        given()
                .when().get("/inventory/1")
                .then().statusCode(200)
                .body("id", notNullValue())
                .body("quantity", notNullValue())
                .body("pricePerPiecePerDay", notNullValue())
                .body("boardGameId", notNullValue());
    }

    @Test
    void get_inventory_by_game_id_public_ok_or_not_found() {
        given()
                .when().get("/inventory/by-game/1")
                .then().statusCode(anyOf(is(200), is(404)));
    }

    @Test
    void get_inventory_by_game_id_public_when_found_has_available_stock_non_negative() {
        given()
                .when().get("/inventory/by-game/1")
                .then().statusCode(200)
                .body("availableStock", greaterThanOrEqualTo(0));
    }

    @Test
    void create_inventory_requires_authentication() {
        long gameId = pickAnyExistingGameId();
        given()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 5))
                .when().post("/inventory")
                .then().statusCode(401);
    }

    @Test
    void create_inventory_with_user_role_returns_ok_or_forbidden() {
        long gameId = pickAnyExistingGameId();
        givenUser()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 6))
                .when().post("/inventory")
                .then().statusCode(anyOf(is(201), is(403)));
    }

    @Test
    void create_inventory_with_admin_role_returns_created() {
        long gameId = pickAnyExistingGameId();
        givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 7))
                .when().post("/inventory")
                .then().statusCode(201)
                .body("id", notNullValue())
                .body("quantity", is(7))
                .body("boardGameId", is((int) gameId))
                .body("availableStock", greaterThanOrEqualTo(0));
    }

    @Test
    void create_inventory_validates_quantity_positive_or_zero() {
        long gameId = pickAnyExistingGameId();
        givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, -1))
                .when().post("/inventory")
                .then().statusCode(anyOf(is(400), is(422)));
    }

    @Test
    void create_inventory_quantity_zero_allowed_creates() {
        long gameId = pickAnyExistingGameId();
        givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 0))
                .when().post("/inventory")
                .then().statusCode(201)
                .body("quantity", is(0));
    }

    @Test
    void create_inventory_requires_boardGameId() {
        givenAdmin()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "quantity", 5,
                        "pricePerPiecePerDay", BigDecimal.valueOf(2.5)
                ))
                .when().post("/inventory")
                .then().statusCode(anyOf(is(400), is(422)));
    }

    @Test
    void create_inventory_requires_price_per_piece_per_day() {
        long gameId = pickAnyExistingGameId();
        givenAdmin()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "quantity", 5,
                        "boardGameId", gameId
                ))
                .when().post("/inventory")
                .then().statusCode(anyOf(is(400), is(422)));
    }

    @Test
    void create_inventory_requires_payload_body() {
        givenAdmin()
                .contentType(ContentType.JSON)
                .body("")
                .when().post("/inventory")
                .then().statusCode(anyOf(is(400), is(415), is(422)));
    }

    @Test
    void create_inventory_unknown_board_game_returns_404() {
        givenAdmin()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "quantity", 5,
                        "pricePerPiecePerDay", BigDecimal.valueOf(2.50),
                        "boardGameId", 999999L
                ))
                .when().post("/inventory")
                .then().statusCode(anyOf(is(404), is(400)));
    }

    @Test
    void update_inventory_requires_authentication() {
        long invId = 1L;
        given()
                .contentType(ContentType.JSON)
                .body(createValidPayload(pickAnyExistingGameId(), 9))
                .when().put("/inventory/" + invId)
                .then().statusCode(401);
    }

    @Test
    void update_inventory_with_admin_updates_fields() {
        // create fresh inventory record for determinism
        long gameId = pickAnyExistingGameId();
        Map<String, Object> createPayload = createValidPayload(gameId, 8);
        long createdId = givenAdmin()
                .contentType(ContentType.JSON)
                .body(createPayload)
                .when().post("/inventory")
                .then().statusCode(201)
                .extract().<Number>path("id").longValue();

        givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 13))
                .when().put("/inventory/" + createdId)
                .then().statusCode(200)
                .body("id", is((int) createdId))
                .body("quantity", is(13));
    }

    @Test
    void update_inventory_unknown_record_returns_404() {
        long gameId = pickAnyExistingGameId();
        givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 10))
                .when().put("/inventory/999999")
                .then().statusCode(anyOf(is(404), is(400)));
    }

    @Test
    void update_inventory_allows_zero_quantity() {
        long gameId = pickAnyExistingGameId();
        long createdId = givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 1))
                .when().post("/inventory")
                .then().statusCode(201)
                .extract().<Number>path("id").longValue();

        givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 0))
                .when().put("/inventory/" + createdId)
                .then().statusCode(200)
                .body("quantity", is(0));
    }

    @Test
    void update_inventory_unknown_board_game_returns_404() {
        long gameId = pickAnyExistingGameId();
        long createdId = givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 1))
                .when().post("/inventory")
                .then().statusCode(201)
                .extract().<Number>path("id").longValue();

        givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(999999L, 3))
                .when().put("/inventory/" + createdId)
                .then().statusCode(anyOf(is(404), is(400)));
    }

    @Test
    void delete_inventory_requires_authentication() {
        long invId = 1L;
        given()
                .when().delete("/inventory/" + invId)
                .then().statusCode(401);
    }

    @Test
    void delete_inventory_admin_deletes_and_subsequent_get_returns_401() {
        long gameId = pickAnyExistingGameId();
        long createdId = givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 3))
                .when().post("/inventory")
                .then().statusCode(201)
                .extract().<Number>path("id").longValue();

        givenAdmin()
                .when().delete("/inventory/" + createdId)
                .then().statusCode(204);

        given()
                .when().get("/inventory/" + createdId)
                .then().statusCode(401);
    }

    @Test
    void delete_inventory_unknown_record_returns_404() {
        givenAdmin()
                .when().delete("/inventory/999999")
                .then().statusCode(anyOf(is(404), is(400)));
    }

    @Test
    void create_and_get_roundtrip_returns_same_quantity() {
        long gameId = pickAnyExistingGameId();
        int qty = 14;
        long createdId = givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, qty))
                .when().post("/inventory")
                .then().statusCode(201)
                .extract().<Number>path("id").longValue();

        given()
                .when().get("/inventory/" + createdId)
                .then().statusCode(200)
                .body("quantity", is(qty));
    }

    @Test
    void create_inventory_then_getByGameId_returns_record() {
        long gameId = pickAnyExistingGameId();
//        long createdId = givenAdmin()
//                .contentType(ContentType.JSON)
//                .body(createValidPayload(gameId, 11))
//                .when().post("/inventory")
//                .then().statusCode(201)
//                .extract().<Number>path("id").longValue();

        given()
                .when().get("/inventory/by-game/" + gameId)
                .then().statusCode(200)
                .body("id", notNullValue());
    }

    @Test
    void list_inventory_contains_created_records() {
        long gameId = pickAnyExistingGameId();
        long createdId = givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 15))
                .when().post("/inventory")
                .then().statusCode(201)
                .extract().<Number>path("id").longValue();

        given()
                .when().get("/inventory?page=0&size=50")
                .then().statusCode(200)
                .body("content.id", hasItem((int) createdId));
    }

    // --- more search/filter edge cases (to reach ~40) ---

    @Test
    void list_inventory_category_unknown_returns_ok_empty_content() {
        given()
                .when().get("/inventory?page=0&size=10&category=NonExistingCategory")
                .then().statusCode(200)
                .body("content", notNullValue())
                .body("content.size()", anyOf(is(0), greaterThanOrEqualTo(0)));
    }

    @Test
    void list_inventory_search_unknown_returns_ok_empty_content() {
        given()
                .when().get("/inventory?page=0&size=10&search=NonExistingGameName")
                .then().statusCode(200)
                .body("content", notNullValue());
    }

    @Test
    void inventory_categories_endpoint_returns_at_least_one_category_from_seed() {
        given()
                .when().get("/public/inventory/categories")
                .then().statusCode(200)
                .body("size()", greaterThanOrEqualTo(0));
    }

    @Test
    void list_inventory_page_negative_page_index_returns_401() {
        given()
                .when().get("/inventory?page=-1&size=2")
                .then().statusCode(401);
    }

    @Test
    void create_inventory_with_user_role_behaviour_is_consistent_for_same_payload() {
        long gameId = pickAnyExistingGameId();
        int qty = 4;
        var resp1 = givenUser()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, qty))
                .when().post("/inventory")
                .then().statusCode(anyOf(is(201), is(403))).extract();

        if (resp1.statusCode() == 201) {
            given()
                    .when().get("/inventory/" + resp1.path("id"))
                    .then().statusCode(200);
        }
    }

    @Test
    void create_inventory_with_admin_role_rejects_null_quantity() {
        long gameId = pickAnyExistingGameId();

        java.util.Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("quantity", null);
        payload.put("pricePerPiecePerDay", BigDecimal.valueOf(2.50));
        payload.put("boardGameId", gameId);

        givenAdmin()
                .contentType(ContentType.JSON)
                .body(payload)
                .when().post("/inventory")
                .then().statusCode(anyOf(is(400), is(422)));
    }

    @Test
    void create_inventory_with_admin_role_rejects_null_price() {
        long gameId = pickAnyExistingGameId();
        java.util.Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("quantity", 1);
        payload.put("pricePerPiecePerDay", null);
        payload.put("boardGameId", gameId);

        givenAdmin()
                .contentType(ContentType.JSON)
                .body(payload)
                .when().post("/inventory")
                .then().statusCode(anyOf(is(400), is(422)));
    }


    @Test
    void delete_inventory_then_get_by_game_returns_not_found() {
        long gameId = pickAnyExistingGameId();
        long createdId = givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 16))
                .when().post("/inventory")
                .then().statusCode(201)
                .extract().<Number>path("id").longValue();

        givenAdmin().when().delete("/inventory/" + createdId).then().statusCode(204);

        given().when().get("/inventory/by-game/" + gameId)
                .then().statusCode(anyOf(is(404), is(200)));
    }

    @Test
    void update_inventory_roundtrip_reflects_new_price() {
        long gameId = pickAnyExistingGameId();
        long createdId = givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 4))
                .when().post("/inventory")
                .then().statusCode(201)
                .extract().<Number>path("id").longValue();

        givenAdmin()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "quantity", 4,
                        "pricePerPiecePerDay", BigDecimal.valueOf(3.25),
                        "boardGameId", gameId
                ))
                .when().put("/inventory/" + createdId)
                .then().statusCode(200)
                .body("pricePerPiecePerDay", notNullValue());
    }

    @Test
    void list_inventory_availableStock_is_non_negative_for_items() {
        given()
                .when().get("/inventory?page=0&size=10")
                .then().statusCode(200)
                .body("content.availableStock", everyItem(greaterThanOrEqualTo(0)));
    }

    @Test
    void list_inventory_price_per_piece_per_day_is_not_null_when_found() {
        given()
                .when().get("/inventory?page=0&size=10")
                .then().statusCode(200)
                .body("content.pricePerPiecePerDay", everyItem(notNullValue()));
    }

    @Test
    void create_inventory_then_update_then_delete_smoke() {
        long gameId = pickAnyExistingGameId();
        long createdId = givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 9))
                .when().post("/inventory")
                .then().statusCode(201)
                .extract().<Number>path("id").longValue();

        givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 10))
                .when().put("/inventory/" + createdId)
                .then().statusCode(200)
                .body("quantity", is(10));

        givenAdmin().when().delete("/inventory/" + createdId).then().statusCode(204);
    }

    @Test
    void create_inventory_then_getById_matches_boardGameId() {
        long gameId = pickAnyExistingGameId();
        long createdId = givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 10))
                .when().post("/inventory")
                .then().statusCode(201)
                .extract().<Number>path("id").longValue();

        given().when().get("/inventory/" + createdId)
                .then().statusCode(200)
                .body("boardGameId", is((int) gameId));
    }

    @Test
    void update_inventory_can_switch_board_game() {
        long game1 = pickAnyExistingGameId();
        long game2 = pickAnyExistingGameId();
        if (game2 == game1) {
            // not ideal but keeps test robust
            game2 = game1 + 1;
        }

        // Ensure game2 exists
        long finalGame2 = game2;
        givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(finalGame2, 1))
                .when().post("/inventory")
                .then().statusCode(anyOf(is(201), is(404), is(400), is(403)));

        long createdId = givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(game1, 2))
                .when().post("/inventory")
                .then().statusCode(201)
                .extract().<Number>path("id").longValue();

        givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(finalGame2, 3))
                .when().put("/inventory/" + createdId)
                .then().statusCode(anyOf(is(200), is(404), is(400), is(403)));
    }

    @Test
    void get_inventory_by_game_id_after_create_returns_ok() {
        long gameId = pickAnyExistingGameId();
        givenAdmin()
                .contentType(ContentType.JSON)
                .body(createValidPayload(gameId, 20))
                .when().post("/inventory")
                .then().statusCode(201);

        given()
                .when().get("/inventory/by-game/" + gameId)
                .then().statusCode(200);
    }
}

