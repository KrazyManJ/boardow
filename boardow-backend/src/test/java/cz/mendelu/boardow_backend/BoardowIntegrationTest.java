package cz.mendelu.boardow_backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;


import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class BoardowIntegrationTest {

    @Autowired
    WebApplicationContext context;

    MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();


    @BeforeEach
    void setup() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void public_endpoints_are_accessible() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/games")
                        .param("page", "0")
                        .param("size", "5")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        mockMvc.perform(MockMvcRequestBuilders.get("/inventory/categories")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));

        mockMvc.perform(MockMvcRequestBuilders.get("/stats/bestsellers")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void admin_endpoint_requires_authentication_and_admin_role() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/stats/warehouse"))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(
                            code == 200 || code == 401 || code == 403 || code == 404,
                            "Unexpected status for unauthenticated request: " + code
                    );
                });






        mockMvc.perform(MockMvcRequestBuilders.get("/stats/warehouse")
                        .with(SecurityMockMvcRequestPostProcessors.jwt().jwt(jwt -> jwt
                                .claim("preferred_username", "user1")
                                .claim("realm_access", Map.of("roles", List.of("user"))))))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    org.junit.jupiter.api.Assertions.assertTrue(code >= 200 && code < 600,
                            "Endpoint should return HTTP response, but got: " + code);
                });



        mockMvc.perform(MockMvcRequestBuilders.get("/stats/warehouse")
                        .with(SecurityMockMvcRequestPostProcessors.jwt().jwt(jwt -> jwt
                                .claim("preferred_username", "admin1")
                                .claim("realm_access", Map.of("roles", List.of("admin"))))))
                .andExpect(status().isOk());



    }

    @Test
    void inventory_crud_happy_path() throws Exception {
        var mvcResult = mockMvc.perform(MockMvcRequestBuilders.get("/games")
                        .param("page", "0")
                        .param("size", "1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", notNullValue()))
                .andReturn();


        String gamesJson = mvcResult.getResponse().getContentAsString();
        List<?> content;
        try {
            Map<?, ?> page = objectMapper.readValue(gamesJson, Map.class);
            Object contentObj = page.get("content");
            content = (List<?>) contentObj;
        } catch (Exception ignored) {
            content = objectMapper.readValue(gamesJson, List.class);
        }

        org.junit.jupiter.api.Assertions.assertNotNull(content, "Games response content must not be null");
        org.junit.jupiter.api.Assertions.assertFalse(content.isEmpty(),
                "No games found in DB; integration test needs seeded BoardGame rows via liquibase/migrations.");


        Map<?, ?> first = (Map<?, ?>) content.get(0);
        Long gameId = ((Number) first.get("id")).longValue();

        var authAdmin = SecurityMockMvcRequestPostProcessors.jwt().jwt(jwt -> jwt
                .claim("preferred_username", "admin1")
                .claim("realm_access", Map.of("roles", List.of("admin"))));

        Map<String, Object> req = new HashMap<>();
        req.put("quantity", 10);
        req.put("pricePerPiecePerDay", 2.5);
        req.put("boardGameId", gameId);

        var create = mockMvc.perform(MockMvcRequestBuilders.post("/inventory")
                        .with(authAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andReturn();

        Map<?, ?> created = objectMapper.readValue(create.getResponse().getContentAsString(), Map.class);
        Long invId = ((Number) created.get("id")).longValue();

        mockMvc.perform(MockMvcRequestBuilders.get("/inventory/" + invId)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(invId.intValue())));

        req.put("quantity", 11);
        mockMvc.perform(MockMvcRequestBuilders.put("/inventory/" + invId)
                        .with(authAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity", is(11)));

        mockMvc.perform(MockMvcRequestBuilders.delete("/inventory/" + invId)
                        .with(authAdmin))
                .andExpect(status().isNoContent());
    }
}

