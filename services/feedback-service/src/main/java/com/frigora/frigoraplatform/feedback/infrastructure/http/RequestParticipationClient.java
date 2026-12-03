package com.frigora.frigoraplatform.feedback.infrastructure.http;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.Objects;

@Component
public class RequestParticipationClient {
    private final RestClient requests;

    public RequestParticipationClient(@Value("${references.service-requests-url}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1500);
        factory.setReadTimeout(2000);
        requests = RestClient.builder().requestFactory(factory).baseUrl(url).build();
    }

    public int providerForReview(
            int requestId, int technicianId, int requesterId, String authorization) {
        var request =
                get(
                        "/api/v1/service-requests/{id}",
                        requestId,
                        authorization,
                        RequestReference.class);
        if (request.id() != requestId
                || request.requesterId() != requesterId
                || request.assignedTo() <= 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!"completed".equals(request.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Request must be completed");
        }
        if (!Objects.equals(request.technicianId(), technicianId)) {
            throw invalidTechnician();
        }
        var interventions =
                get(
                        "/api/v1/interventions/serviceRequest/{id}",
                        requestId,
                        authorization,
                        InterventionReference[].class);
        if (Arrays.stream(interventions)
                .noneMatch(
                        item ->
                                item.serviceRequestId() == requestId
                                        && item.technicianId() == technicianId
                                        && "COMPLETED".equals(item.status()))) {
            throw invalidTechnician();
        }
        return request.assignedTo();
    }

    private <T> T get(String path, int id, String authorization, Class<T> type) {
        try {
            T result =
                    requests.get()
                            .uri(path, id)
                            .header(HttpHeaders.AUTHORIZATION, authorization)
                            .retrieve()
                            .body(type);
            if (result == null) {
                throw unavailable();
            }
            return result;
        } catch (HttpClientErrorException.NotFound | HttpClientErrorException.Forbidden exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        } catch (RestClientException exception) {
            throw unavailable();
        }
    }

    private static ResponseStatusException invalidTechnician() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Technician did not complete an intervention");
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE, "Service Requests is unavailable");
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RequestReference(
            int id, int requesterId, int assignedTo, Integer technicianId, String status) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record InterventionReference(int serviceRequestId, int technicianId, String status) {}
}
