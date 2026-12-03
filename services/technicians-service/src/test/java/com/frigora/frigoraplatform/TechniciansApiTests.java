package com.frigora.frigoraplatform;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@SpringBootTest(
        properties = {
            "spring.datasource.url=jdbc:h2:mem:technicians;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
            "spring.datasource.driver-class-name=org.h2.Driver",
            "spring.datasource.username=sa",
            "spring.datasource.password=",
            "iam.jwt.secret=" + TechniciansApiTests.TEST_KEY
        })
@AutoConfigureMockMvc
class TechniciansApiTests {
    static final String TEST_KEY = "technicians-test-fixture-signing-key";
    private static final String TECHNICIANS = "/api/v1/technicians";
    private static final String DETAILS =
            """
            {"name":"Tech","specialty":"Refrigeration","phone":"555"}
            """;

    @Autowired private MockMvc mvc;

    @Test
    void providerCannotUseOtherProvidersIds() throws Exception {
        String provider = bearer(101, "Provider");
        String other = bearer(102, "Provider");
        mvc.perform(get(TECHNICIANS)).andExpect(status().isUnauthorized());
        mvc.perform(get(TECHNICIANS).header("Authorization", bearer(103, "Owner")))
                .andExpect(status().isForbidden());
        mvc.perform(
                        post(TECHNICIANS)
                                .header("Authorization", other)
                                .contentType("application/json")
                                .content(
                                        """
{"name":"Tech","specialty":"Repair","phone":"555","providerId":101}
"""))
                .andExpect(status().isForbidden());
        mvc.perform(
                        post(TECHNICIANS)
                                .header("Authorization", provider)
                                .contentType("application/json")
                                .content(DETAILS))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.providerId").value(101));
        var result =
                mvc.perform(get(TECHNICIANS).header("Authorization", provider))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.length()").value(1))
                        .andReturn();
        int id = JsonPath.read(result.getResponse().getContentAsString(), "$[0].id");
        String path = TECHNICIANS + "/" + id;
        mvc.perform(get(TECHNICIANS).header("Authorization", other))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mvc.perform(get(TECHNICIANS).param("providerId", "101").header("Authorization", other))
                .andExpect(status().isForbidden());
        mvc.perform(get(path).header("Authorization", other)).andExpect(status().isNotFound());
        mvc.perform(
                        put(path)
                                .header("Authorization", other)
                                .contentType("application/json")
                                .content(DETAILS))
                .andExpect(status().isNotFound());
        mvc.perform(delete(path).header("Authorization", other)).andExpect(status().isOk());
        mvc.perform(get(path).header("Authorization", provider)).andExpect(status().isOk());
        mvc.perform(delete(path).header("Authorization", provider)).andExpect(status().isOk());
        mvc.perform(get(path).header("Authorization", provider)).andExpect(status().isNotFound());
    }

    private static String bearer(int id, String role) {
        return "Bearer "
                + Jwts.builder()
                        .subject("test-" + id)
                        .claim("userId", id)
                        .claim("role", role)
                        .expiration(Date.from(Instant.now().plusSeconds(60)))
                        .signWith(Keys.hmacShaKeyFor(TEST_KEY.getBytes(StandardCharsets.UTF_8)))
                        .compact();
    }
}
