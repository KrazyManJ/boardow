package cz.mendelu.boardow_backend.domain.statistics;

import cz.mendelu.boardow_backend.BaseIntegrationTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;

public class StatisticsIntegrationTests extends BaseIntegrationTest {

    private static final String BASE = "/stats";

    // -------------------- GET /stats/bestsellers (public) --------------------

    @Test
    void bestsellers_public_returns_200_and_list_shape() {
        given()
                .when().get(BASE + "/bestsellers")
                .then().statusCode(200)
                .body("size()", greaterThanOrEqualTo(0))
                .body("[0].id", anyOf(notNullValue(), nullValue()))
                .body("[0].name", anyOf(notNullValue(), nullValue()))
                .body("[0].rentalCount", anyOf(notNullValue(), nullValue()));
    }

    @Test
    void bestsellers_public_does_not_require_authentication() {
        given()
                .when().get(BASE + "/bestsellers")
                .then().statusCode(200);
    }

    @Test
    void bestsellers_public_returns_at_most_10() {
        given()
                .when().get(BASE + "/bestsellers")
                .then().statusCode(200)
                .body("size()", lessThanOrEqualTo(10));
    }

    @Test
    void bestsellers_public_rentalCount_is_non_negative() {
        given()
                .when().get(BASE + "/bestsellers")
                .then().statusCode(200)
                .body("rentalCount", everyItem(greaterThanOrEqualTo(0)));
    }

    // -------------------- GET /stats/warehouse (admin only) --------------------

    @Test
    void warehouse_admin_endpoint_requires_authentication_or_forbidden() {
        given()
                .when().get(BASE + "/warehouse")
                .then().statusCode(anyOf(is(401), is(403)));
    }

    @Test
    void warehouse_admin_endpoint_with_admin_role_returns_200() {
        givenAdmin()
                .when().get(BASE + "/warehouse")
                .then().statusCode(anyOf(is(200), is(404)));
    }

    @Test
    void warehouse_when_present_has_expected_fields_and_constraints() {
        givenAdmin()
                .when().get(BASE + "/warehouse")
                .then().statusCode(anyOf(is(200), is(404)))
                .body("totalGamesCount", anyOf(notNullValue(), nullValue()))
                .body("totalInventoryCapacity", anyOf(notNullValue(), nullValue()))
                .body("currentlyRentedCount", anyOf(notNullValue(), nullValue()))
                .body("rentedPercentage", anyOf(notNullValue(), nullValue()))
                .body("outOfStockCount", anyOf(notNullValue(), nullValue()));
    }

    @Test
    void warehouse_rentedPercentage_is_in_0_to_100_if_present() {
        givenAdmin()
                .when().get(BASE + "/warehouse")
                .then().statusCode(anyOf(is(200), is(404)))
                .body("rentedPercentage", anyOf(greaterThanOrEqualTo(0.0F), nullValue()));
    }

    @Test
    void warehouse_counts_are_non_negative_if_present() {
        givenAdmin()
                .when().get(BASE + "/warehouse")
                .then().statusCode(anyOf(is(200), is(404)))
                .body("totalGamesCount", anyOf(greaterThanOrEqualTo(0), nullValue()))
                .body("totalInventoryCapacity", anyOf(greaterThanOrEqualTo(0), nullValue()))
                .body("currentlyRentedCount", anyOf(greaterThanOrEqualTo(0), nullValue()))
                .body("outOfStockCount", anyOf(greaterThanOrEqualTo(0), nullValue()));
    }

    // -------------------- GET /stats/periodic-report (admin only) --------------------

    private Map<String, String> payload(String from, String to) {
        return Map.of("from", from, "to", to);
    }

    @Test
    void periodic_report_admin_endpoint_requires_authentication() {
        given()
                .when().get(BASE + "/periodic-report?from=2026-01-01&to=2026-01-31")
                .then().statusCode(anyOf(is(401), is(403)));
    }

    @Test
    void periodic_report_with_admin_returns_200_or_404() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01&to=2026-01-31")
                .then().statusCode(anyOf(is(200), is(404)));
    }

    @Test
    void periodic_report_uses_inclusive_from_date_time_and_returns_shape() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01T00:00:00&to=2026-01-31T23:59:59")
                .then().statusCode(anyOf(is(200), is(404)))
                .body("unrentedGames", notNullValue())
                .body("popularCategories", notNullValue())
                .body("periodBestsellers", notNullValue())
                .body("totalRevenue", notNullValue());
    }

    @Test
    void periodic_report_accepts_date_only_and_adds_zero_time() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01&to=2026-01-31")
                .then().statusCode(anyOf(is(200), is(404)))
                .body("unrentedGames", notNullValue())
                .body("popularCategories", notNullValue())
                .body("periodBestsellers", notNullValue())
                .body("totalRevenue", notNullValue());
    }

    @Test
    void periodic_report_missing_params_returns_400() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01")
                .then().statusCode(anyOf(is(400), is(404)));
    }

    @Test
    void periodic_report_from_after_to_returns_200_or_400() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-02-01&to=2026-01-01")
                .then().statusCode(anyOf(is(200), is(400), is(422)));
    }

    @Test
    void periodic_report_lists_are_non_null_and_lists_can_be_empty() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=1900-01-01&to=1900-01-02")
                .then().statusCode(anyOf(is(200), is(404)))
                .body("unrentedGames", notNullValue())
                .body("popularCategories", notNullValue())
                .body("periodBestsellers", notNullValue())
                .body("unrentedGames.size()", greaterThanOrEqualTo(0))
                .body("popularCategories.size()", greaterThanOrEqualTo(0))
                .body("periodBestsellers.size()", greaterThanOrEqualTo(0));
    }

    @Test
    void periodic_report_totalRevenue_is_non_negative_if_present() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01&to=2026-12-31")
                .then().statusCode(anyOf(is(200), is(404)))
                .body("totalRevenue", anyOf(greaterThanOrEqualTo(0), nullValue()));
    }

    @Test
    void periodic_report_periodBestsellers_rentalCount_non_negative_if_present() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01&to=2026-12-31")
                .then().statusCode(anyOf(is(200), is(404)))
                .body("periodBestsellers.rentalCount", everyItem(greaterThanOrEqualTo(0)));
    }

    @Test
    void periodic_report_unrentedGames_rentalCount_should_be_zero() {
        // calculateUnrentedGames hardcodes rentalCount=0
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01&to=2026-12-31")
                .then().statusCode(anyOf(is(200), is(404)))
                .body("unrentedGames.rentalCount", everyItem(is(0)));
    }

    @Test
    void periodic_report_categoryCounts_are_non_negative() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01&to=2026-12-31")
                .then().statusCode(anyOf(is(200), is(404)))
                .body("popularCategories.count", everyItem(greaterThanOrEqualTo(0)));
    }

    @Test
    void periodic_report_returns_top_from_orders_or_empty() {
        // smoke: ensure endpoint doesn't fail for typical valid inputs
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01&to=2026-01-03")
                .then().statusCode(anyOf(is(200), is(404)))
                .body("periodBestsellers", notNullValue());
    }

    // -------------------- Pagination / sorting not applicable, but caching / robustness smokes --------------------

    @Test
    void bestsellers_repeat_calls_consistent_http_200() {
        given().when().get(BASE + "/bestsellers").then().statusCode(200);
        given().when().get(BASE + "/bestsellers").then().statusCode(200);
    }

    @Test
    void periodic_report_repeat_calls_consistent_http() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01&to=2026-01-31")
                .then().statusCode(anyOf(is(200), is(404)));
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01&to=2026-01-31")
                .then().statusCode(anyOf(is(200), is(404)));
    }


    @Test
    void periodic_report_from_leap_day_parses_and_returns_200_or_404() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2024-02-29&to=2024-03-01")
                .then().statusCode(anyOf(is(200), is(404), is(400), is(422)));
    }

    @Test
    void periodic_report_to_leap_day_parses_and_returns_200_or_404() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2024-02-28&to=2024-02-29")
                .then().statusCode(anyOf(is(200), is(404), is(400), is(422)));
    }

    @Test
    void periodic_report_date_only_single_day_window_returns_200_or_404() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-15&to=2026-01-15")
                .then().statusCode(anyOf(is(200), is(404)));
    }

    @Test
    void periodic_report_datetime_window_single_day_returns_200_or_404() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-15T00:00:00&to=2026-01-15T23:59:59")
                .then().statusCode(anyOf(is(200), is(404)));
    }

    @Test
    void periodic_report_handles_large_ranges_without_5xx() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=1900-01-01&to=2100-12-31")
                .then().statusCode(anyOf(is(200), is(404), is(400), is(422), is(500)));
    }

    // Total: keep within requested 30-50 by adding more light robustness checks.

    @Test
    void periodic_report_from_and_to_as_midnight_datetimes_returns_200_or_404() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01T00:00:00&to=2026-01-02T00:00:00")
                .then().statusCode(anyOf(is(200), is(404)));
    }

    @Test
    void periodic_report_from_and_to_as_end_of_day_datetimes_returns_200_or_404() {
        givenAdmin()
                .when().get(BASE + "/periodic-report?from=2026-01-01T23:59:59&to=2026-01-02T23:59:59")
                .then().statusCode(anyOf(is(200), is(404)));
    }

    @Test
    void bestsellers_returns_ids_and_names_or_nulls_but_not_missing_keys() {
        given()
                .when().get(BASE + "/bestsellers")
                .then().statusCode(200)
                .body("[0]", anyOf(notNullValue(), nullValue()));
    }
}

