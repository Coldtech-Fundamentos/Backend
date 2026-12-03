package com.frigora.frigoraplatform.technicians.interfaces.rest;

import com.frigora.frigoraplatform.shared.infrastructure.security.JwtIdentity;
import com.frigora.frigoraplatform.technicians.application.internal.TechnicianService;
import com.frigora.frigoraplatform.technicians.domain.model.commands.CreateTechnicianCommand;
import com.frigora.frigoraplatform.technicians.interfaces.rest.resources.CreateTechnicianResource;
import com.frigora.frigoraplatform.technicians.interfaces.rest.resources.TechnicianResource;
import com.frigora.frigoraplatform.technicians.interfaces.rest.resources.UpdateTechnicianResource;
import com.frigora.frigoraplatform.technicians.interfaces.rest.transform.TechnicianResourceFromEntityAssembler;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/technicians")
@Tag(name = "Technicians")
@RequiredArgsConstructor
public class TechniciansController {
    private final TechnicianService technicians;

    @PostMapping
    public ResponseEntity<TechnicianResource> createTechnician(
            @AuthenticationPrincipal JwtIdentity actor,
            @Valid @RequestBody CreateTechnicianResource resource) {
        checkProvider(resource.providerId(), actor.userId());
        var command =
                new CreateTechnicianCommand(
                        resource.name(), resource.specialty(), resource.phone(), actor.userId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        TechnicianResourceFromEntityAssembler.toResourceFromEntity(
                                technicians.create(command)));
    }

    @GetMapping("/{technicianId}")
    public ResponseEntity<TechnicianResource> getTechnicianById(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int technicianId) {
        return ResponseEntity.of(
                technicians
                        .find(technicianId, actor.userId())
                        .map(TechnicianResourceFromEntityAssembler::toResourceFromEntity));
    }

    @GetMapping
    public List<TechnicianResource> getAllTechnicians(
            @AuthenticationPrincipal JwtIdentity actor,
            @RequestParam(required = false) Integer providerId) {
        checkProvider(providerId, actor.userId());
        return technicians.list(actor.userId()).stream()
                .map(TechnicianResourceFromEntityAssembler::toResourceFromEntity)
                .toList();
    }

    @PutMapping("/{technicianId}")
    public ResponseEntity<TechnicianResource> updateTechnician(
            @AuthenticationPrincipal JwtIdentity actor,
            @PathVariable int technicianId,
            @Valid @RequestBody UpdateTechnicianResource resource) {
        return ResponseEntity.of(
                technicians
                        .update(
                                technicianId,
                                actor.userId(),
                                resource.name(),
                                resource.specialty(),
                                resource.phone())
                        .map(TechnicianResourceFromEntityAssembler::toResourceFromEntity));
    }

    @DeleteMapping("/{technicianId}")
    public ResponseEntity<Void> deleteTechnician(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int technicianId) {
        technicians.delete(technicianId, actor.userId());
        return ResponseEntity.ok().build();
    }

    private static void checkProvider(Integer providerId, int actorId) {
        if (providerId != null && providerId != actorId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }
}
