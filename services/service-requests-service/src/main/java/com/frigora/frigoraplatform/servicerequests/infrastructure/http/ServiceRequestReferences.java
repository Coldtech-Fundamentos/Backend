package com.frigora.frigoraplatform.servicerequests.infrastructure.http;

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

@Component
public class ServiceRequestReferences {
    private final RestClient iam;
    private final RestClient assets;
    private final RestClient technicians;

    public ServiceRequestReferences(
            @Value("${references.iam-url}") String iamUrl,
            @Value("${references.assets-url}") String assetsUrl,
            @Value("${references.technicians-url}") String techniciansUrl) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(1500);
        requests.setReadTimeout(2000);
        var builder = RestClient.builder().requestFactory(requests);
        iam = builder.clone().baseUrl(iamUrl).build();
        assets = builder.clone().baseUrl(assetsUrl).build();
        technicians = builder.baseUrl(techniciansUrl).build();
    }

    public record VerifiedAssets(String siteName, String equipmentName) {}

    public VerifiedAssets verifyCreation(
            int ownerId, int siteId, int equipmentId, int providerId, String authorization) {
        var site = get(assets, "/api/v1/sites/{id}", authorization, AssetReference.class, siteId);
        var equipment =
                get(
                        assets,
                        "/api/v1/equipment/{id}",
                        authorization,
                        AssetReference.class,
                        equipmentId);
        if (site.id() != siteId
                || site.ownerId() != ownerId
                || equipment.id() != equipmentId
                || equipment.ownerId() != ownerId) {
            throw invalidReference();
        }
        if (providerId != 0) {
            var providers =
                    get(
                            iam,
                            "/api/v1/users/role/Provider",
                            authorization,
                            ProviderReference[].class);
            if (Arrays.stream(providers).noneMatch(provider -> provider.id() == providerId)) {
                throw invalidReference();
            }
        }
        return new VerifiedAssets(site.name(), equipment.name());
    }

    public String verifyTechnician(int providerId, int technicianId, String authorization) {
        var technician =
                get(
                        technicians,
                        "/api/v1/technicians/{id}",
                        authorization,
                        TechnicianReference.class,
                        technicianId);
        if (technician.id() != technicianId || technician.providerId() != providerId) {
            throw invalidReference();
        }
        return technician.name();
    }

    private static <T> T get(
            RestClient client, String path, String authorization, Class<T> type, Object... ids) {
        try {
            T result =
                    client.get()
                            .uri(path, ids)
                            .header(HttpHeaders.AUTHORIZATION, authorization)
                            .retrieve()
                            .body(type);
            if (result == null) {
                throw unavailable();
            }
            return result;
        } catch (HttpClientErrorException.NotFound | HttpClientErrorException.Forbidden exception) {
            throw invalidReference();
        } catch (RestClientException exception) {
            throw unavailable();
        }
    }

    private static ResponseStatusException invalidReference() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Invalid or inaccessible reference");
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE, "Reference service unavailable");
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record AssetReference(int id, int ownerId, String name) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ProviderReference(int id) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TechnicianReference(int id, int providerId, String name) {}
}
