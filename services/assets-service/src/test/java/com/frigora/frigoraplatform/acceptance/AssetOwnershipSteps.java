package com.frigora.frigoraplatform.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.boot.test.web.server.LocalServerPort;

import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

public class AssetOwnershipSteps {
    @LocalServerPort private int port;

    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();
    private String assetPath;
    private HttpResponse<String> response;

    @Given("owner {int} has registered a {string} with a different owner in the payload")
    public void registerAsset(int ownerId, String resource) throws Exception {
        String body =
                switch (resource) {
                    case "sites" ->
                            """
{"name":"North","address":"1 Main","contactName":"Alex","phone":"555","ownerId":999}
""";
                    case "equipment" ->
                            """
                            {"model":"M1","type":"freezer","serial":"%s","status":"active",
                             "name":"Freezer","manufacturer":"Frigora","online":true,"ownerId":999}
                            """
                                    .formatted(UUID.randomUUID());
                    default -> throw new IllegalArgumentException("Unknown asset: " + resource);
                };
        String collection = "/api/v1/" + resource;
        response =
                client.send(
                        request(collection, ownerId)
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(body))
                                .build(),
                        HttpResponse.BodyHandlers.ofString());
        statusIs(201);
        assetBelongsTo(ownerId);
        long id = json.readTree(response.body()).path("id").asLong();
        assertThat(id).isPositive();
        assetPath = collection + "/" + id;
    }

    @When("owner {int} requests the registered asset")
    public void getAsset(int ownerId) throws Exception {
        response =
                client.send(
                        request(assetPath, ownerId).build(), HttpResponse.BodyHandlers.ofString());
    }

    @When("owner {int} deletes the registered asset")
    public void deleteAsset(int ownerId) throws Exception {
        response =
                client.send(
                        request(assetPath, ownerId).DELETE().build(),
                        HttpResponse.BodyHandlers.ofString());
    }

    @When("an anonymous client lists {string}")
    public void listAssets(String resource) throws Exception {
        response =
                client.send(
                        request("/api/v1/" + resource, null).build(),
                        HttpResponse.BodyHandlers.ofString());
    }

    @Then("the response status is {int}")
    public void statusIs(int status) {
        assertThat(response.statusCode()).isEqualTo(status);
    }

    @Then("the asset belongs to owner {int}")
    public void assetBelongsTo(int ownerId) {
        assertThat(json.readTree(response.body()).path("ownerId").asInt()).isEqualTo(ownerId);
    }

    private HttpRequest.Builder request(String path, Integer ownerId) {
        var builder =
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                        .timeout(Duration.ofSeconds(10));
        if (ownerId != null) {
            var key =
                    Keys.hmacShaKeyFor(
                            AssetsAcceptanceConfiguration.JWT_FIXTURE.getBytes(
                                    StandardCharsets.UTF_8));
            String jwt =
                    Jwts.builder()
                            .subject("owner-" + ownerId)
                            .claim("userId", ownerId)
                            .expiration(Date.from(Instant.now().plusSeconds(60)))
                            .signWith(key)
                            .compact();
            builder.header("Authorization", "Bearer " + jwt);
        }
        return builder;
    }
}
