package com.frigora.frigoraplatform;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@SpringBootTest(
        properties = {
            "spring.datasource.url=jdbc:h2:mem:monitoring;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
            "spring.datasource.driver-class-name=org.h2.Driver",
            "spring.datasource.username=sa",
            "spring.datasource.password=",
            "monitoring.jwt.secret=" + MonitoringApiTests.TEST_KEY
        })
@AutoConfigureMockMvc
class MonitoringApiTests {
    static final String TEST_KEY = "monitoring-local-test-fixture-only";
    private static final String ALERTS = "/api/v1/alert";

    @Autowired private MockMvc mvc;

    @Test
    void preservesAlertContractAndScopesQueriesAndMutationsToTheTenant() throws Exception {
        String owner = bearer(21);
        String otherOwner = bearer(22);
        var created =
                mvc.perform(
                                post(ALERTS)
                                        .header("Authorization", owner)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
{"equipmentId":2147483648,"siteId":41,"type":"Temperature",
 "severity":"Warning","description":"Temperature exceeded the limit",
 "status":"active","tenantId":22}
"""))
                        .andExpect(status().isCreated())
                        .andExpect(header().exists("Location"))
                        .andExpect(jsonPath("$.tenantId").value(21))
                        .andExpect(jsonPath("$.equipmentId").value(2147483648L))
                        .andExpect(jsonPath("$.siteId").value(41))
                        .andExpect(jsonPath("$.status").value("active"))
                        .andReturn()
                        .getResponse();
        String alert = created.getHeader("Location");

        mvc.perform(get(ALERTS).param("equipmentId", "2147483648").header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tenantId").value(21));
        mvc.perform(
                        get(ALERTS)
                                .param("equipmentId", "2147483648")
                                .header("Authorization", otherOwner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mvc.perform(get(alert).header("Authorization", otherOwner))
                .andExpect(status().isNotFound());
        mvc.perform(patch(alert + "/acknowledge").header("Authorization", otherOwner))
                .andExpect(status().isNotFound());
        mvc.perform(delete(alert).header("Authorization", otherOwner))
                .andExpect(status().isNotFound());
        mvc.perform(patch(alert + "/acknowledge").header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("acknowledged"));
        mvc.perform(get(alert).header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("acknowledged"));
        mvc.perform(delete(alert).header("Authorization", owner)).andExpect(status().isNoContent());
        mvc.perform(get(alert).header("Authorization", owner)).andExpect(status().isNotFound());
    }

    @Test
    void publishesAlertDocsAndRequiresJwtForBusinessRoutes() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/alert'].post").exists());
        mvc.perform(get(ALERTS)).andExpect(status().isUnauthorized());
    }

    private static String bearer(int userId) {
        var key = Keys.hmacShaKeyFor(TEST_KEY.getBytes(StandardCharsets.UTF_8));
        return "Bearer "
                + Jwts.builder()
                        .subject("owner-" + userId)
                        .claim("userId", userId)
                        .expiration(Date.from(Instant.now().plusSeconds(60)))
                        .signWith(key)
                        .compact();
    }
}
