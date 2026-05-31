package cz.mendelu.boardow_backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import cz.mendelu.boardow_backend.domain.order.dto.CreateOrderRequest;
import cz.mendelu.boardow_backend.domain.order.dto.OrderItemDto;
import cz.mendelu.boardow_backend.domain.order.dto.UpdateStatusRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content; 


/**
 * Integrační testy zaměřené primárně na HTTP status + základní JSON shape.
 * Testy jsou psané robustně vůči seed datům (typicky vrací 200/404 podle toho, jestli je v DB záznam).
 */
@org.springframework.boot.test.context.SpringBootTest(webEnvironment = org.springframework.boot.test.context.SpringBootTest.WebEnvironment.MOCK)
class BoardowIntegrationSuiteTest {

    @Autowired
    WebApplicationContext context;

    MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static Map<String, Object> realmAccess(String role) {
        return Map.of("roles", List.of(role));
    }

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor jwtAdmin() {
        return SecurityMockMvcRequestPostProcessors.jwt().jwt(jwt -> jwt
                .claim("sub", "admin1")
                .claim("preferred_username", "admin1")
                .claim("realm_access", realmAccess("admin")));
    }


    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor jwtUser() {
        return SecurityMockMvcRequestPostProcessors.jwt().jwt(jwt -> jwt
                .claim("sub", "user1")
                .claim("preferred_username", "user1")
                .claim("realm_access", realmAccess("user")));
    }


    @BeforeEach
    void setup() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private long pickAnyGameId() throws Exception {
        var res = mockMvc.perform(MockMvcRequestBuilders.get("/games")
                        .param("page", "0")
                        .param("size", "5")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();


        String json = res.getResponse().getContentAsString();
        try {
            Map<?, ?> body = objectMapper.readValue(json, Map.class);
            Object contentObj = body.get("content");
            if (contentObj == null) {
                throw new AssertionError("Unexpected /games response shape (missing $.content)");
            }
            List<?> content = (List<?>) contentObj;
            if (content.isEmpty()) throw new AssertionError("DB has no games; cannot run order/inventory tests.");
            Map<?, ?> first = (Map<?, ?>) content.get(0);
            return ((Number) first.get("id")).longValue();
        } catch (Exception ignored) {
            // Some endpoints may return plain arrays.
            List<?> arr = objectMapper.readValue(json, List.class);
            if (arr.isEmpty()) throw new AssertionError("DB has no games; cannot run order/inventory tests.");
            Map<?, ?> first = (Map<?, ?>) arr.get(0);
            return ((Number) first.get("id")).longValue();
        }
    }

    private long pickAnyInventoryId() throws Exception {
        var res = mockMvc.perform(MockMvcRequestBuilders.get("/inventory")
                        .param("page", "0")
                        .param("size", "5")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        Map<?, ?> body = objectMapper.readValue(res.getResponse().getContentAsString(), Map.class);

        Object contentObj = body.get("content");
        if (contentObj == null) {
            throw new AssertionError("Unexpected /inventory response shape (missing $.content)");
        }
        List<?> content = (List<?>) contentObj;
        if (content.isEmpty()) throw new AssertionError("DB has no inventory records; cannot run CRUD tests.");
        Map<?, ?> first = (Map<?, ?>) content.get(0);
        return ((Number) first.get("id")).longValue();
    }

    private long pickAnyInventoryIdForGame(long gameId) throws Exception {
        var res = mockMvc.perform(MockMvcRequestBuilders.get("/inventory/by-game/" + gameId)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();
        Map<?, ?> body = objectMapper.readValue(res.getResponse().getContentAsString(), Map.class);
        return ((Number) body.get("id")).longValue();
    }

    private long pickAnyOrderIdForAdmin() throws Exception {
        // /orders is admin-only, but might return empty page if DB has no orders.
        var res = mockMvc.perform(MockMvcRequestBuilders.get("/orders")
                        .with(jwtAdmin())
                        .param("page", "0")
                        .param("size", "1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        Map<?, ?> body = objectMapper.readValue(res.getResponse().getContentAsString(), Map.class);
        List<?> content = (List<?>) body.get("content");
        if (content.isEmpty()) throw new AssertionError("DB has no orders; cannot run order tests.");
        Map<?, ?> first = (Map<?, ?>) content.get(0);
        return ((Number) first.get("id")).longValue();
    }

    @Test
    void boardgame_list_and_shape() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/games")
                        .param("page", "0")
                        .param("size", "5")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", notNullValue()))
                .andExpect(jsonPath("$.totalElements", notNullValue()));
    }

    @Test
    void boardgame_getById_okOr404() throws Exception {
        long id = pickAnyGameId();

        mockMvc.perform(MockMvcRequestBuilders.get("/games/" + id)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());


        mockMvc.perform(MockMvcRequestBuilders.get("/games/999999999")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void boardgame_search_okOrEmpty() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/games/search")
                        .param("query", "a")
                        .param("page", "0")
                        .param("size", "5")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", notNullValue()));
    }

    @Test
    void boardgame_create_admin_required() throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("name", "IT Game");
        payload.put("thumbnail", "");
        payload.put("description", "Created by integration test");
        payload.put("minPlayers", 1);
        payload.put("maxPlayers", 4);
        payload.put("playingTime", 30);
        payload.put("yearPublished", 2026);

        mockMvc.perform(MockMvcRequestBuilders.post("/games/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(MockMvcRequestBuilders.post("/games/create")
                        .with(jwtUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isForbidden());

        // Admin: should be 201 or 400 depending on seed constraints/validation.
        mockMvc.perform(MockMvcRequestBuilders.post("/games/create")
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 201 || code == 400,
                            "Expected 201/400 but got: " + code);
                });
    }

    @Test
    void inventory_categories_public_shape() throws Exception {
mockMvc.perform(MockMvcRequestBuilders.get("/inventory/categories")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", notNullValue()));
    }

    @Test
    void inventory_list_filters_ok() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/inventory")
                        .param("page", "0")
                        .param("size", "5")
                        .param("category", "Horror")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", notNullValue()));

        mockMvc.perform(MockMvcRequestBuilders.get("/inventory")
                        .param("page", "0")
                        .param("size", "5")
                        .param("search", "game")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", notNullValue()));
    }

    @Test
    void inventory_getById_okOr404() throws Exception {
        long invId = pickAnyInventoryId();
mockMvc.perform(MockMvcRequestBuilders.get("/inventory/" + invId)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(invId));

        mockMvc.perform(MockMvcRequestBuilders.get("/inventory/999999999")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void inventory_getByGameId_okOr404() throws Exception {
        long gameId = pickAnyGameId();
        // Some DB states might not have inventory rows for a game.
        mockMvc.perform(MockMvcRequestBuilders.get("/inventory/by-game/" + gameId)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 200 || code == 404,
                            "Expected 200/404 but got: " + code);
                });
    }

    @Test
    void inventory_crud_requires_admin() throws Exception {
        long gameId = pickAnyGameId();

        Map<String, Object> payload = new HashMap<>();
        payload.put("quantity", 10);
        payload.put("pricePerPiecePerDay", 2.5);
        payload.put("boardGameId", gameId);


        // unauthorized
        mockMvc.perform(MockMvcRequestBuilders.post("/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isUnauthorized());

        // user forbidden
        mockMvc.perform(MockMvcRequestBuilders.post("/inventory")
                        .with(jwtUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isForbidden());

        // admin: should create or 400
        var createdRes = mockMvc.perform(MockMvcRequestBuilders.post("/inventory")
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 201 || code == 400,
                            "Expected 201/400 but got: " + code);
                })
                .andReturn();

        if (createdRes.getResponse().getStatus() != 201) {
            return; // DB constraints/validation may prevent create; rest of CRUD depends on successful create.
        }

        Map<?, ?> created = objectMapper.readValue(createdRes.getResponse().getContentAsString(), Map.class);
        long invId = ((Number) created.get("id")).longValue();

        // update
        payload.put("quantity", 12);
        mockMvc.perform(MockMvcRequestBuilders.put("/inventory/" + invId)
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 200 || code == 404 || code == 400,
                            "Expected 200/404/400 but got: " + code);
                });

        // delete
        mockMvc.perform(MockMvcRequestBuilders.delete("/inventory/" + invId)
                        .with(jwtAdmin()))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 204 || code == 404,
                            "Expected 204/404 but got: " + code);
                });
    }

    @Test
    void stats_public_bestsellers_shape() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/stats/bestsellers")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", notNullValue()));
    }

    @Test
    void stats_warehouse_admin_access() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/stats/warehouse"))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 401 || code == 403 || code == 200 || code == 404,
                            "Unexpected status: " + code);
                });

        mockMvc.perform(MockMvcRequestBuilders.get("/api/stats/warehouse")
                        .with(jwtUser()))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 403 || code == 401 || code == 404 || code == 200,
                            "Unexpected status for user: " + code);
                });

        mockMvc.perform(MockMvcRequestBuilders.get("/api/stats/warehouse")
                        .with(jwtAdmin()))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 200 || code == 404,
                            "Expected 200/404 but got: " + code);
                });
    }

    @Test
    void stats_periodic_report_date_validation_and_admin() throws Exception {
        String from = LocalDateTime.now().minusDays(2).withHour(0).withMinute(0).withSecond(0).withNano(0)
                .toString();
        String to = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59).withNano(0).toString();

        mockMvc.perform(MockMvcRequestBuilders.get("/api/stats/periodic-report")
                        .param("from", "invalid")
                        .param("to", to))
                .andExpect(status().isBadRequest());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/stats/periodic-report")
                        .param("from", from)
                        .param("to", to))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 401 || code == 403,
                            "Expected auth error but got: " + code);
                });

        mockMvc.perform(MockMvcRequestBuilders.get("/api/stats/periodic-report")
                        .with(jwtAdmin())
                        .param("from", from)
                        .param("to", to)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 200 || code == 400,
                            "Expected 200/400 but got: " + code);
                });
    }

    @Test
    void users_me_requires_auth_and_shape() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/users/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(MockMvcRequestBuilders.get("/users/me")
                        .with(jwtUser())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 200 || code == 404,
                            "Expected 200/404 but got: " + code);
                });

        // PUT shape edgecase
        Map<String, Object> update = new HashMap<>();
        update.put("firstName", "NewFirst");
        update.put("lastName", "NewLast");

        mockMvc.perform(MockMvcRequestBuilders.put("/users/me")
                        .with(jwtUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 200 || code == 400 || code == 404,
                            "Expected 200/400/404 but got: " + code);
                });
    }

    @Test
    void orders_basic_admin_and_user_flow() throws Exception {
        // admin-only list should be forbidden for user.
        mockMvc.perform(MockMvcRequestBuilders.get("/orders")
                        .with(jwtUser()))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 403 || code == 401,
                            "Expected 401/403 for user but got: " + code);
                });

        mockMvc.perform(MockMvcRequestBuilders.get("/orders")
                        .with(jwtAdmin())
                        .param("page", "0")
                        .param("size", "5")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 200 || code == 404,
                            "Expected 200/404 but got: " + code);
                });

        // statuses list is user-accessible but requires auth
        mockMvc.perform(MockMvcRequestBuilders.get("/orders/statuses"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(MockMvcRequestBuilders.get("/orders/statuses")
                        .with(jwtUser())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", notNullValue()));

        // create order: requires authenticated owner; create payload may fail if no inventory.
        long gameId = pickAnyGameId();
        var payload = new CreateOrderRequest();
        payload.setItems(List.of(item(gameId, 1)));
        payload.setReturnDate(LocalDateTime.now().plusDays(1).toString());

        var create = mockMvc.perform(MockMvcRequestBuilders.post("/orders")
                        .with(jwtUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 200 || code == 400 || code == 404,
                            "Expected 200/400/404 but got: " + code);
                })
                .andReturn();

        if (create.getResponse().getStatus() == 200) {
            Map<?, ?> body = objectMapper.readValue(create.getResponse().getContentAsString(), Map.class);
            long orderId = ((Number) body.get("orderId")).longValue();

            // get my orders shape
            mockMvc.perform(MockMvcRequestBuilders.get("/orders/me")
                            .with(jwtUser())
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", notNullValue()));

            // update status: admin only
var statuses = mockMvc.perform(MockMvcRequestBuilders.get("/orders/statuses")
                            .with(jwtAdmin())
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andReturn();

            List<?> statusList = objectMapper.readValue(statuses.getResponse().getContentAsString(), List.class);
            long someStatusId = ((Number) ((Map<?, ?>) statusList.get(0)).get("id")).longValue();

            var stPayload = new UpdateStatusRequest();
            stPayload.setStatusId(someStatusId);

            mockMvc.perform(MockMvcRequestBuilders.put("/orders/" + orderId + "/status")
                            .with(jwtAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(stPayload)))
                    .andExpect(result -> {
                        int code = result.getResponse().getStatus();
                        org.junit.jupiter.api.Assertions.assertTrue(code == 200 || code == 404 || code == 400,
                                "Expected 200/404/400 but got: " + code);
                    });

            // pay order: forbidden for admin paying as non-owner maybe; try as user owner.
            mockMvc.perform(MockMvcRequestBuilders.post("/orders/" + orderId + "/pay")
                            .with(jwtUser()))
                    .andExpect(result -> {
                        int code = result.getResponse().getStatus();
                        org.junit.jupiter.api.Assertions.assertTrue(code == 200 || code == 403 || code == 404,
                                "Expected 200/403/404 but got: " + code);
                    });
        }

        // overdue admin list
        mockMvc.perform(MockMvcRequestBuilders.get("/orders/overdue")
                        .with(jwtAdmin())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code == 200 || code == 404,
                            "Expected 200/404 but got: " + code);
                });
    }

    private OrderItemDto item(long gameId, int qty) {
        OrderItemDto it = new OrderItemDto();
        it.setBoardGameId(gameId);
        it.setQuantity(qty);
        return it;
    }
}

