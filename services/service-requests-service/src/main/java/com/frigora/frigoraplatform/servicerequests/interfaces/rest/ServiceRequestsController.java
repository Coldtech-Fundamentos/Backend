package com.frigora.frigoraplatform.servicerequests.interfaces.rest;

import static com.frigora.frigoraplatform.servicerequests.interfaces.rest.transform.ServiceRequestResourceFromEntityAssembler.toResourceFromEntity;

import com.frigora.frigoraplatform.servicerequests.application.internal.ServiceRequests;
import com.frigora.frigoraplatform.servicerequests.domain.model.commands.CreateServiceRequestCommand;
import com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.ServiceRequestStatus.EServiceRequestStatus;
import com.frigora.frigoraplatform.servicerequests.interfaces.rest.resources.AssignTechnicianToServiceRequestResource;
import com.frigora.frigoraplatform.servicerequests.interfaces.rest.resources.AvailableServiceRequestResource;
import com.frigora.frigoraplatform.servicerequests.interfaces.rest.resources.CreateServiceRequestResource;
import com.frigora.frigoraplatform.servicerequests.interfaces.rest.resources.ServiceRequestResource;
import com.frigora.frigoraplatform.servicerequests.interfaces.rest.transform.CreateServiceRequestCommandFromResourceAssembler;
import com.frigora.frigoraplatform.servicerequests.interfaces.rest.transform.ServiceRequestResourceFromEntityAssembler;
import com.frigora.frigoraplatform.shared.infrastructure.security.JwtIdentity;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/service-requests")
@Tag(name = "Service Requests")
@RequiredArgsConstructor
public class ServiceRequestsController {
    private final ServiceRequests requests;

    @PostMapping
    @Operation(operationId = "CreateServiceRequest")
    public ResponseEntity<ServiceRequestResource> createServiceRequest(
            @AuthenticationPrincipal JwtIdentity actor,
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION)
                    String authorization,
            @Valid @RequestBody CreateServiceRequestResource resource) {
        CreateServiceRequestCommand command;
        try {
            command =
                    CreateServiceRequestCommandFromResourceAssembler.toCommandFromResource(
                            resource);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid request type or priority");
        }
        var created = toResourceFromEntity(requests.create(command, actor, authorization));
        return ResponseEntity.created(URI.create("/api/v1/service-requests/" + created.id()))
                .body(created);
    }

    @GetMapping("/{serviceRequestId}")
    @Operation(operationId = "GetServiceRequestById")
    public ServiceRequestResource getServiceRequestById(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int serviceRequestId) {
        return toResourceFromEntity(requests.get(serviceRequestId, actor));
    }

    @GetMapping("/available")
    @Operation(operationId = "ListAvailableServiceRequests")
    public List<AvailableServiceRequestResource> listAvailableServiceRequests(
            @AuthenticationPrincipal JwtIdentity actor) {
        return requests.available(actor).stream()
                .map(
                        request ->
                                new AvailableServiceRequestResource(
                                        request.getId(),
                                        request.getType().getType(),
                                        request.getPriority().getPriority()))
                .toList();
    }

    @GetMapping("/requester/{requesterId}")
    @Operation(operationId = "GetServiceRequestsByRequesterId")
    public List<ServiceRequestResource> getServiceRequestsByRequesterId(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int requesterId) {
        return requests.byRequester(requesterId, actor).stream()
                .map(ServiceRequestResourceFromEntityAssembler::toResourceFromEntity)
                .toList();
    }

    @GetMapping("/provider/{providerId}")
    @Operation(operationId = "GetServiceRequestsByProviderId")
    public List<ServiceRequestResource> getServiceRequestsByProviderId(
            @AuthenticationPrincipal JwtIdentity actor,
            @PathVariable int providerId,
            @RequestParam(required = false) String status) {
        EServiceRequestStatus filter;
        try {
            filter =
                    status == null || status.isBlank()
                            ? null
                            : EServiceRequestStatus.fromJson(status);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid request status");
        }
        return requests.byProvider(providerId, filter, actor).stream()
                .map(ServiceRequestResourceFromEntityAssembler::toResourceFromEntity)
                .toList();
    }

    @PatchMapping("/{serviceRequestId}/accept")
    @Operation(operationId = "AcceptServiceRequest")
    public ServiceRequestResource acceptServiceRequest(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int serviceRequestId) {
        return toResourceFromEntity(requests.accept(serviceRequestId, actor));
    }

    @PatchMapping("/{serviceRequestId}/reject")
    @Operation(operationId = "RejectServiceRequest")
    public ServiceRequestResource rejectServiceRequest(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int serviceRequestId) {
        return toResourceFromEntity(
                requests.transition(serviceRequestId, EServiceRequestStatus.REJECTED, actor));
    }

    @PatchMapping("/{serviceRequestId}/cancel")
    @Operation(operationId = "CancelServiceRequest")
    public ServiceRequestResource cancelServiceRequest(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int serviceRequestId) {
        return toResourceFromEntity(
                requests.transition(serviceRequestId, EServiceRequestStatus.CANCELED, actor));
    }

    @PatchMapping("/{serviceRequestId}/assign-technician")
    @Operation(operationId = "AssignTechnicianToServiceRequest")
    public ServiceRequestResource assignTechnicianToServiceRequest(
            @AuthenticationPrincipal JwtIdentity actor,
            @PathVariable int serviceRequestId,
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION)
                    String authorization,
            @Valid @RequestBody AssignTechnicianToServiceRequestResource resource) {
        return toResourceFromEntity(
                requests.assignTechnician(
                        serviceRequestId, resource.technicianId(), actor, authorization));
    }

    @PatchMapping("/{serviceRequestId}/complete")
    @Operation(operationId = "CompleteServiceRequest")
    public ServiceRequestResource completeServiceRequest(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int serviceRequestId) {
        return toResourceFromEntity(
                requests.transition(serviceRequestId, EServiceRequestStatus.COMPLETED, actor));
    }

    @DeleteMapping("/{serviceRequestId}")
    @Operation(operationId = "DeleteServiceRequest")
    public ResponseEntity<Void> deleteServiceRequest(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int serviceRequestId) {
        requests.delete(serviceRequestId, actor);
        return ResponseEntity.ok().build();
    }
}
