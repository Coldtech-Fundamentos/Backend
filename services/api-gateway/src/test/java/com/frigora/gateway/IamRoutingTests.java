package com.frigora.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class IamRoutingTests {
    private static final String PRESENTATION_ORIGIN = "https://presentation.example";
    private static final HttpServer IAM = upstream("iam");
    private static final HttpServer MONOLITH = upstream("monolith");
    private static final HttpServer ASSETS = upstream("assets");
    private static final HttpServer MONITORING = upstream("monitoring");
    private static final HttpServer REPORTING = upstream("reporting");
    private static final HttpServer SERVICE_REQUESTS = upstream("service-requests");
    private static final HttpServer TECHNICIANS = upstream("technicians");
    private static final HttpServer FEEDBACK = upstream("feedback");
    @LocalServerPort int port;

    private static HttpServer upstream(String name) {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext(
                    "/",
                    exchange -> {
                        byte[] body = exchange.getRequestBody().readAllBytes();
                        exchange.getResponseHeaders().set("X-Upstream", name);
                        exchange.getResponseHeaders()
                                .set("X-Path", exchange.getRequestURI().toString());
                        exchange.getResponseHeaders().set("X-Method", exchange.getRequestMethod());
                        String authorization =
                                exchange.getRequestHeaders().getFirst("Authorization");
                        if (authorization != null) {
                            exchange.getResponseHeaders().set("X-Authorization", authorization);
                        }
                        String origin = exchange.getRequestHeaders().getFirst("Origin");
                        if (origin != null) {
                            exchange.getResponseHeaders().set("X-Upstream-Origin", origin);
                        }
                        exchange.sendResponseHeaders(200, body.length == 0 ? -1 : body.length);
                        exchange.getResponseBody().write(body);
                        exchange.close();
                    });
            server.start();
            return server;
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    @DynamicPropertySource
    static void destinations(DynamicPropertyRegistry properties) {
        properties.add("IAM_SERVICE_URL", () -> url(IAM));
        properties.add("MONOLITH_URL", () -> url(MONOLITH));
        properties.add("ASSETS_SERVICE_URL", () -> url(ASSETS));
        properties.add("MONITORING_SERVICE_URL", () -> url(MONITORING));
        properties.add("REPORTING_SERVICE_URL", () -> url(REPORTING));
        properties.add("SERVICE_REQUESTS_SERVICE_URL", () -> url(SERVICE_REQUESTS));
        properties.add("TECHNICIANS_SERVICE_URL", () -> url(TECHNICIANS));
        properties.add("FEEDBACK_SERVICE_URL", () -> url(FEEDBACK));
        properties.add("ANGULAR_PRESENTATION_ORIGIN", () -> PRESENTATION_ORIGIN);
    }

    private static String url(HttpServer server) {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterAll
    static void close() {
        IAM.stop(0);
        MONOLITH.stop(0);
        ASSETS.stop(0);
        MONITORING.stop(0);
        REPORTING.stop(0);
        SERVICE_REQUESTS.stop(0);
        TECHNICIANS.stop(0);
        FEEDBACK.stop(0);
    }

    @Test
    void validatesThePresentationOriginBeforeForwardingToIam() throws Exception {
        var client = HttpClient.newHttpClient();
        var uri = URI.create("http://localhost:" + port + "/api/v1/authentication/sign-in");
        var accepted =
                client.send(
                        HttpRequest.newBuilder(uri)
                                .header("Origin", PRESENTATION_ORIGIN)
                                .POST(HttpRequest.BodyPublishers.noBody())
                                .build(),
                        HttpResponse.BodyHandlers.discarding());
        assertThat(accepted.statusCode()).isEqualTo(200);
        assertThat(accepted.headers().firstValue("Access-Control-Allow-Origin"))
                .contains(PRESENTATION_ORIGIN);
        assertThat(accepted.headers().firstValue("X-Upstream")).contains("iam");
        assertThat(accepted.headers().firstValue("X-Upstream-Origin")).isEmpty();

        var rejected =
                client.send(
                        HttpRequest.newBuilder(uri)
                                .header("Origin", "https://untrusted.example")
                                .POST(HttpRequest.BodyPublishers.noBody())
                                .build(),
                        HttpResponse.BodyHandlers.discarding());
        assertThat(rejected.statusCode()).isEqualTo(403);
        assertThat(rejected.headers().firstValue("X-Upstream")).isEmpty();
    }

    @Test
    void swaggerUiUsesGatewayRoutesForIndependentServices() throws Exception {
        var client = HttpClient.newHttpClient();
        var config =
                client.send(
                        HttpRequest.newBuilder(
                                        URI.create(
                                                "http://localhost:"
                                                        + port
                                                        + "/v3/api-docs/swagger-config"))
                                .build(),
                        HttpResponse.BodyHandlers.ofString());
        assertThat(config.statusCode()).isEqualTo(200);
        for (String service :
                List.of(
                        "iam",
                        "assets",
                        "reporting",
                        "monitoring",
                        "service-requests",
                        "technicians",
                        "feedback")) {
            String path = "/openapi/" + service;
            assertThat(config.body()).contains(path);
            var response =
                    client.send(
                            HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                                    .build(),
                            HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.headers().firstValue("X-Upstream")).contains(service);
            assertThat(response.headers().firstValue("X-Path")).contains("/v3/api-docs");
        }
    }

    @Test
    void routesMaintenanceContextsToTheirConfiguredServices() throws Exception {
        var client = HttpClient.newHttpClient();
        for (var route :
                Map.of(
                                "/api/v1/service-requests/19/assign-technician", "service-requests",
                                "/api/v1/interventions/serviceRequest/19", "service-requests",
                                "/api/v1/technicians?providerId=3", "technicians",
                                "/api/v1/reviews/service-request/19", "feedback")
                        .entrySet()) {
            String path = route.getKey();
            var request =
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                            .header("Authorization", "Bearer synthetic");
            if (path.endsWith("assign-technician")) {
                request.header("Content-Type", "application/json")
                        .method(
                                "PATCH",
                                HttpRequest.BodyPublishers.ofString("{\"technicianId\":7}"));
            }
            var response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.headers().firstValue("X-Upstream")).contains(route.getValue());
            assertThat(response.headers().firstValue("X-Path")).contains(path);
            assertThat(response.headers().firstValue("X-Authorization"))
                    .contains("Bearer synthetic");
            if (path.endsWith("assign-technician")) {
                assertThat(response.headers().firstValue("X-Method")).contains("PATCH");
                assertThat(response.body()).isEqualTo("{\"technicianId\":7}");
            }
        }
    }

    @Test
    void monitoringRoutePreservesEquipmentFilter() throws Exception {
        String path = "/api/v1/alert?equipmentId=2147483648";
        var response =
                HttpClient.newHttpClient()
                        .send(
                                HttpRequest.newBuilder(
                                                URI.create("http://localhost:" + port + path))
                                        .build(),
                                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("X-Upstream")).contains("monitoring");
        assertThat(response.headers().firstValue("X-Path")).contains(path);
    }

    @Test
    void explicitServiceDestinationsPreserveContractsAndOtherRoutes() throws Exception {
        var client = HttpClient.newHttpClient();
        for (String path :
                List.of(
                        "/api/v1/authentication/sign-in",
                        "/api/v1/authentication/sign-up",
                        "/api/v1/users",
                        "/api/v1/users/42",
                        "/api/v1/users/role/Owner",
                        "/api/v1/reports",
                        "/api/v1/reports/42",
                        "/api/v1/sites/42",
                        "/api/v1/equipment/42")) {
            String method = path.contains("authentication") ? "POST" : "GET";
            String body = method.equals("POST") ? "{\"username\":\"synthetic\"}" : "";
            var response =
                    client.send(
                            HttpRequest.newBuilder(
                                            URI.create(
                                                    "http://localhost:" + port + path + "?test=1"))
                                    .header("Authorization", "Bearer synthetic")
                                    .header("Content-Type", "application/json")
                                    .method(method, HttpRequest.BodyPublishers.ofString(body))
                                    .build(),
                            HttpResponse.BodyHandlers.ofString());
            String destination =
                    path.contains("/reports")
                            ? "reporting"
                            : path.contains("/sites") || path.contains("/equipment")
                                    ? "assets"
                                    : "iam";
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.headers().firstValue("X-Upstream")).contains(destination);
            assertThat(response.headers().firstValue("X-Path")).contains(path + "?test=1");
            assertThat(response.headers().firstValue("X-Method")).contains(method);
            assertThat(response.headers().firstValue("X-Authorization"))
                    .contains("Bearer synthetic");
            assertThat(response.body()).isEqualTo(body);
        }
    }
}
