package com.frigora.frigoraplatform;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sun.net.httpserver.HttpServer;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@SpringBootTest(
        properties = {
            "spring.datasource.url=jdbc:h2:mem:feedback;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
            "spring.datasource.driver-class-name=org.h2.Driver",
            "spring.datasource.username=sa",
            "spring.datasource.password=",
            "iam.jwt.secret=" + FeedbackApiTests.TEST_KEY
        })
@AutoConfigureMockMvc
class FeedbackApiTests {
    static final String TEST_KEY = "feedback-test-fixture-signing-key";
    private static final String REVIEWS = "/api/v1/reviews";
    private static final String OWNER = bearer(21, "Owner");
    private static final HttpServer UPSTREAM = startUpstream();
    private static final String REVIEW =
            """
            {"serviceRequestId":%d,"technicianId":%d,"rating":5,"comment":"Good service"}
            """;

    @Autowired private MockMvc mvc;

    @DynamicPropertySource
    static void upstreamUrl(DynamicPropertyRegistry properties) {
        properties.add(
                "references.service-requests-url",
                () -> "http://127.0.0.1:" + UPSTREAM.getAddress().getPort());
    }

    @AfterAll
    static void stopUpstream() {
        UPSTREAM.stop(0);
    }

    @Test
    void onlyRequesterCanReviewAnInterventionAndOnlyParticipantsCanRead() throws Exception {
        mvc.perform(
                        post(REVIEWS)
                                .header("Authorization", bearer(22, "Owner"))
                                .contentType("application/json")
                                .content(REVIEW.formatted(14, 9)))
                .andExpect(status().isNotFound());
        mvc.perform(
                        post(REVIEWS)
                                .header("Authorization", bearer(31, "Provider"))
                                .contentType("application/json")
                                .content(REVIEW.formatted(14, 9)))
                .andExpect(status().isForbidden());
        mvc.perform(
                        post(REVIEWS)
                                .header("Authorization", OWNER)
                                .contentType("application/json")
                                .content(REVIEW.formatted(13, 9)))
                .andExpect(status().isConflict());
        mvc.perform(
                        post(REVIEWS)
                                .header("Authorization", OWNER)
                                .contentType("application/json")
                                .content(REVIEW.formatted(14, 10)))
                .andExpect(status().isBadRequest());
        mvc.perform(
                        post(REVIEWS)
                                .header("Authorization", OWNER)
                                .contentType("application/json")
                                .content(REVIEW.formatted(15, 9)))
                .andExpect(status().isBadRequest());
        String path =
                mvc.perform(
                                post(REVIEWS)
                                        .header("Authorization", OWNER)
                                        .contentType("application/json")
                                        .content(REVIEW.formatted(14, 9)))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.serviceRequestId").value(14))
                        .andReturn()
                        .getResponse()
                        .getHeader("Location");
        mvc.perform(get(path).header("Authorization", bearer(22, "Owner")))
                .andExpect(status().isNotFound());
        mvc.perform(get(path).header("Authorization", bearer(31, "Provider")))
                .andExpect(status().isOk());
        mvc.perform(
                        get(REVIEWS + "/service-request/14")
                                .header("Authorization", bearer(32, "Provider")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    private static HttpServer startUpstream() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext(
                    "/",
                    exchange -> {
                        try (exchange) {
                            if (!OWNER.equals(
                                    exchange.getRequestHeaders().getFirst("Authorization"))) {
                                exchange.sendResponseHeaders(404, -1);
                                return;
                            }
                            String path = exchange.getRequestURI().getPath();
                            String response =
                                    switch (path) {
                                        case "/api/v1/service-requests/13" ->
                                                "{\"id\":13,\"requesterId\":21,\"assignedTo\":31,\"status\":\"pending\"}";
                                        case "/api/v1/service-requests/14" ->
                                                "{\"id\":14,\"requesterId\":21,\"assignedTo\":31,\"technicianId\":9,\"status\":\"completed\"}";
                                        case "/api/v1/service-requests/15" ->
                                                "{\"id\":15,\"requesterId\":21,\"assignedTo\":31,\"technicianId\":9,\"status\":\"completed\"}";
                                        case "/api/v1/interventions/serviceRequest/14" ->
                                                "[{\"serviceRequestId\":14,\"technicianId\":9,\"status\":\"COMPLETED\"}]";
                                        case "/api/v1/interventions/serviceRequest/15" -> "[]";
                                        default ->
                                                throw new IllegalArgumentException(
                                                        "Unexpected upstream request path");
                                    };
                            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
                            exchange.getResponseHeaders().set("Content-Type", "application/json");
                            exchange.sendResponseHeaders(200, bytes.length);
                            exchange.getResponseBody().write(bytes);
                        }
                    });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static String bearer(int id, String role) {
        return "Bearer "
                + Jwts.builder()
                        .subject("test-" + id)
                        .claim("userId", id)
                        .claim("role", role)
                        .expiration(Date.from(Instant.now().plusSeconds(300)))
                        .signWith(Keys.hmacShaKeyFor(TEST_KEY.getBytes(StandardCharsets.UTF_8)))
                        .compact();
    }
}
