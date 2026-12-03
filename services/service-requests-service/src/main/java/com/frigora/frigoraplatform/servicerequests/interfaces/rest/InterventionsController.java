package com.frigora.frigoraplatform.servicerequests.interfaces.rest;

import static com.frigora.frigoraplatform.servicerequests.interfaces.rest.transform.InterventionResourceFromEntityAssembler.toResourceFromEntity;

import com.frigora.frigoraplatform.servicerequests.application.internal.Interventions;
import com.frigora.frigoraplatform.servicerequests.interfaces.rest.resources.InterventionResource;
import com.frigora.frigoraplatform.servicerequests.interfaces.rest.resources.RecordInterventionResource;
import com.frigora.frigoraplatform.servicerequests.interfaces.rest.transform.InterventionResourceFromEntityAssembler;
import com.frigora.frigoraplatform.servicerequests.interfaces.rest.transform.RecordInterventionCommandFromResourceAssembler;
import com.frigora.frigoraplatform.shared.infrastructure.security.JwtIdentity;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/interventions")
@Tag(name = "Interventions")
@RequiredArgsConstructor
public class InterventionsController {
    private final Interventions interventions;

    @PostMapping
    @Operation(operationId = "RecordIntervention")
    public ResponseEntity<InterventionResource> recordIntervention(
            @AuthenticationPrincipal JwtIdentity actor,
            @Valid @RequestBody RecordInterventionResource resource) {
        var command =
                RecordInterventionCommandFromResourceAssembler.toCommandFromResource(resource);
        var created = toResourceFromEntity(interventions.record(command, actor));
        return ResponseEntity.created(URI.create("/api/v1/interventions/" + created.id()))
                .body(created);
    }

    @GetMapping("/{interventionId}")
    @Operation(operationId = "GetInterventionById")
    public InterventionResource getInterventionById(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int interventionId) {
        return toResourceFromEntity(interventions.get(interventionId, actor));
    }

    @GetMapping("/serviceRequest/{serviceRequestId}")
    @Operation(operationId = "GetInterventionsByServiceRequestId")
    public List<InterventionResource> getInterventionsByServiceRequestId(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int serviceRequestId) {
        return interventions.byRequest(serviceRequestId, actor).stream()
                .map(InterventionResourceFromEntityAssembler::toResourceFromEntity)
                .toList();
    }
}
