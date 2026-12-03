package com.frigora.frigoraplatform;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.frigora.frigoraplatform.servicerequests.infrastructure.http.ServiceRequestReferences;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

@SpringBootTest(
        properties = {
            "spring.datasource.url=jdbc:h2:mem:service_requests;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
            "spring.datasource.driver-class-name=org.h2.Driver",
            "spring.datasource.username=sa",
            "spring.datasource.password=",
            "iam.jwt.secret=" + ServiceRequestsApiTests.TEST_KEY
        })
@AutoConfigureMockMvc
class ServiceRequestsApiTests {
    static final String TEST_KEY = "service-requests-test-fixture-signing";
    private static final String REQUESTS = "/api/v1/service-requests";
    private static final String INTERVENTIONS = "/api/v1/interventions";
    private static final String CREATE =
            """
            {"requesterId":%d,"siteId":8,"equipmentId":9,"assignedTo":31,
             "type":"Corrective","priority":"High","description":"Inspection required"}
            """;

    @Autowired private MockMvc mvc;
    @MockitoBean private ServiceRequestReferences references;

    @Test
    void listsOnlyRedactedOpenRequestsAndAllowsExactlyOneProviderToClaim() throws Exception {
        String owner = bearer(121, "Owner");
        String first = bearer(131, "Provider");
        String second = bearer(132, "Provider");
        when(references.verifyCreation(121, 8, 9, 0, owner))
                .thenReturn(
                        new ServiceRequestReferences.VerifiedAssets(
                                "Private site", "Private equipment"));
        String path =
                mvc.perform(
                                post(REQUESTS)
                                        .header("Authorization", owner)
                                        .contentType("application/json")
                                        .content(
                                                """
                                                {"siteId":8,"equipmentId":9,"type":"corrective",
                                                 "priority":"high","description":"Private notes"}
                                                """))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.assignedTo").value(0))
                        .andReturn()
                        .getResponse()
                        .getHeader("Location");
        String id = path.substring(path.lastIndexOf('/') + 1);
        String listing = REQUESTS + "/available";
        mvc.perform(get(listing)).andExpect(status().isUnauthorized());
        mvc.perform(get(listing).header("Authorization", owner)).andExpect(status().isForbidden());
        for (String provider : new String[] {first, second}) {
            mvc.perform(get(listing).header("Authorization", provider))
                    .andExpect(status().isOk())
                    .andExpect(
                            content()
                                    .json(
                                            "[{\"id\":"
                                                    + id
                                                    + ",\"type\":\"corrective\",\"priority\":\"high\"}]",
                                            org.springframework.test.json.JsonCompareMode.STRICT));
            mvc.perform(get(path).header("Authorization", provider))
                    .andExpect(status().isNotFound());
            mvc.perform(patch(path + "/reject").header("Authorization", provider))
                    .andExpect(status().isNotFound());
        }
        var firstClaim = CompletableFuture.supplyAsync(() -> claim(path, first));
        var secondClaim = CompletableFuture.supplyAsync(() -> claim(path, second));
        boolean firstWon = firstClaim.get() == 200;
        org.junit.jupiter.api.Assertions.assertEquals(firstWon ? 404 : 200, secondClaim.get());
        if (!firstWon) {
            org.junit.jupiter.api.Assertions.assertEquals(404, firstClaim.get());
        }
        String winner = firstWon ? first : second;
        String loser = firstWon ? second : first;
        mvc.perform(get(listing).header("Authorization", loser)).andExpect(content().json("[]"));
        mvc.perform(get(path).header("Authorization", loser)).andExpect(status().isNotFound());
        mvc.perform(patch(path + "/accept").header("Authorization", winner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.siteName").value("Private site"));
        mvc.perform(get(path).header("Authorization", owner))
                .andExpect(jsonPath("$.assignedTo").value(firstWon ? 131 : 132));
    }

    private int claim(String path, String provider) {
        try {
            return mvc.perform(patch(path + "/accept").header("Authorization", provider))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        } catch (Exception exception) {
            throw new CompletionException(exception);
        }
    }

    @Test
    void checksParticipantsAndReferencesThroughoutRequestLifecycle() throws Exception {
        String owner = bearer(21, "Owner");
        String provider = bearer(31, "Provider");
        String other = bearer(32, "Provider");
        mvc.perform(
                        post(REQUESTS)
                                .header("Authorization", owner)
                                .contentType("application/json")
                                .content(CREATE.formatted(22)))
                .andExpect(status().isForbidden());
        when(references.verifyCreation(21, 8, 9, 31, owner))
                .thenReturn(new ServiceRequestReferences.VerifiedAssets("North", "Freezer"));
        String path =
                mvc.perform(
                                post(REQUESTS)
                                        .header("Authorization", owner)
                                        .contentType("application/json")
                                        .content(
                                                """
                                                {"siteId":8,"equipmentId":9,"assignedTo":31,
                                                 "type":"Corrective","priority":"High"}
                                                """))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.requesterId").value(21))
                        .andExpect(jsonPath("$.status").value("pending"))
                        .andReturn()
                        .getResponse()
                        .getHeader("Location");
        verify(references).verifyCreation(21, 8, 9, 31, owner);

        mvc.perform(get(path).header("Authorization", provider))
                .andExpect(jsonPath("$.siteName").value("North"))
                .andExpect(jsonPath("$.equipmentName").value("Freezer"));
        mvc.perform(get(path).header("Authorization", other)).andExpect(status().isNotFound());
        mvc.perform(patch(path + "/accept").header("Authorization", other))
                .andExpect(status().isNotFound());
        mvc.perform(patch(path + "/complete").header("Authorization", provider))
                .andExpect(status().isConflict());
        mvc.perform(patch(path + "/accept").header("Authorization", provider))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("accepted"));

        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST))
                .when(references)
                .verifyTechnician(31, 16, provider);
        mvc.perform(
                        patch(path + "/assign-technician")
                                .header("Authorization", provider)
                                .contentType("application/json")
                                .content("{\"technicianId\":16}"))
                .andExpect(status().isBadRequest());
        mvc.perform(
                        patch(path + "/assign-technician")
                                .header("Authorization", provider)
                                .contentType("application/json")
                                .content("{\"technicianId\":15}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("inProgress"));
        verify(references).verifyTechnician(31, 15, provider);
        mvc.perform(patch(path + "/complete").header("Authorization", provider))
                .andExpect(status().isConflict());

        String requestId = path.substring(path.lastIndexOf('/') + 1);
        String record =
                """
                {"serviceRequestId":%s,"technicianId":%d,"startTime":"2026-01-01T10:00:00",
                 "endTime":"2026-01-01T11:00:00","photoUrls":["https://example.test/photo"]}
                """;
        mvc.perform(
                        post(INTERVENTIONS)
                                .header("Authorization", provider)
                                .contentType("application/json")
                                .content(record.formatted(requestId, 16)))
                .andExpect(status().isBadRequest());
        String intervention =
                mvc.perform(
                                post(INTERVENTIONS)
                                        .header("Authorization", provider)
                                        .contentType("application/json")
                                        .content(record.formatted(requestId, 15)))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getHeader("Location");
        mvc.perform(get(intervention).header("Authorization", other))
                .andExpect(status().isNotFound());
        mvc.perform(
                        get(INTERVENTIONS + "/serviceRequest/" + requestId)
                                .header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$[0].photoUrls[0]").value("https://example.test/photo"));
        mvc.perform(patch(path + "/complete").header("Authorization", provider))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("completed"));
        mvc.perform(patch(path + "/cancel").header("Authorization", owner))
                .andExpect(status().isConflict());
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
