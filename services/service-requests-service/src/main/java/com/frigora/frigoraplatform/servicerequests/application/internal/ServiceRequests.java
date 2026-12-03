package com.frigora.frigoraplatform.servicerequests.application.internal;

import static com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.ServiceRequestStatus.EServiceRequestStatus.ACCEPTED;
import static com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.ServiceRequestStatus.EServiceRequestStatus.CANCELED;
import static com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.ServiceRequestStatus.EServiceRequestStatus.COMPLETED;
import static com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.ServiceRequestStatus.EServiceRequestStatus.IN_PROGRESS;
import static com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.ServiceRequestStatus.EServiceRequestStatus.PENDING;
import static com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.ServiceRequestStatus.EServiceRequestStatus.REJECTED;

import com.frigora.frigoraplatform.servicerequests.domain.model.aggregates.ServiceRequest;
import com.frigora.frigoraplatform.servicerequests.domain.model.commands.CreateServiceRequestCommand;
import com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.InterventionStatus;
import com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.ServiceRequestStatus.EServiceRequestStatus;
import com.frigora.frigoraplatform.servicerequests.infrastructure.http.ServiceRequestReferences;
import com.frigora.frigoraplatform.servicerequests.infrastructure.persistence.jpa.repositories.InterventionRepository;
import com.frigora.frigoraplatform.servicerequests.infrastructure.persistence.jpa.repositories.ServiceRequestRepository;
import com.frigora.frigoraplatform.shared.infrastructure.security.JwtIdentity;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ServiceRequests {
    private final ServiceRequestRepository requests;
    private final InterventionRepository interventions;
    private final ServiceRequestReferences references;

    public ServiceRequest create(
            CreateServiceRequestCommand command, JwtIdentity actor, String authorization) {
        if (!"Owner".equals(actor.role())
                || (command.requesterId() != null
                        && command.requesterId() != 0
                        && command.requesterId() != actor.userId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        var assets =
                references.verifyCreation(
                        actor.userId(),
                        command.siteId(),
                        command.equipmentId(),
                        command.assignedTo(),
                        authorization);
        return requests.save(
                new ServiceRequest(
                        actor.userId(),
                        command.siteId(),
                        command.equipmentId(),
                        command.assignedTo(),
                        command.origin(),
                        command.type(),
                        command.priority(),
                        command.description(),
                        assets.siteName(),
                        assets.equipmentName()));
    }

    public ServiceRequest get(int id, JwtIdentity actor) {
        var request =
                "Owner".equals(actor.role())
                        ? requests.findByIdAndRequesterIdValueAndDeletedFalse(id, actor.userId())
                        : requests.findByIdAndAssignedToValueAndDeletedFalse(id, actor.userId());
        return request.orElseThrow(ServiceRequests::notFound);
    }

    public List<ServiceRequest> byRequester(int requesterId, JwtIdentity actor) {
        requireActor(actor, "Owner", requesterId);
        return requests.findAllByRequesterIdValueAndDeletedFalse(actor.userId());
    }

    public List<ServiceRequest> byProvider(
            int providerId, EServiceRequestStatus status, JwtIdentity actor) {
        requireActor(actor, "Provider", providerId);
        return status == null
                ? requests.findAllByAssignedToValueAndDeletedFalse(actor.userId())
                : requests.findAllByAssignedToValueAndStatusStatusAndDeletedFalse(
                        actor.userId(), status);
    }

    public List<ServiceRequest> available(JwtIdentity actor) {
        requireActor(actor, "Provider", actor.userId());
        return requests.findAllByAssignedToValueAndStatusStatusAndDeletedFalseOrderByIdDesc(
                0, PENDING);
    }

    @Transactional
    public ServiceRequest accept(int id, JwtIdentity actor) {
        if (!"Provider".equals(actor.role())) {
            throw notFound();
        }
        var request =
                requests.findForUpdateByIdAndDeletedFalse(id)
                        .orElseThrow(ServiceRequests::notFound);
        int assignedTo = request.getAssignedTo().getValue();
        var current = request.getStatus().getStatus();
        if (assignedTo != actor.userId() && (assignedTo != 0 || current != PENDING)) {
            throw notFound();
        }
        if (current != ACCEPTED) {
            requireState(current == PENDING);
            request.accept(actor.userId());
        }
        return request;
    }

    @Transactional
    public ServiceRequest transition(int id, EServiceRequestStatus target, JwtIdentity actor) {
        var request = target == CANCELED ? lockForRequester(id, actor) : lockForProvider(id, actor);
        var current = request.getStatus().getStatus();
        if (current == target) {
            return request;
        }
        switch (target) {
            case REJECTED -> {
                requireState(current == PENDING);
                request.reject();
            }
            case CANCELED -> {
                requireState(current == PENDING || current == ACCEPTED || current == IN_PROGRESS);
                request.cancel();
            }
            case COMPLETED -> {
                requireState(current == IN_PROGRESS);
                var technician = request.getTechnicianId();
                if (technician == null
                        || !interventions
                                .existsByServiceRequestIdValueAndTechnicianIdValueAndStatus(
                                        id, technician.getValue(), InterventionStatus.COMPLETED)) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT, "A completed intervention is required");
                }
                request.complete();
            }
            default -> throw new IllegalArgumentException("Unsupported status transition");
        }
        return request;
    }

    @Transactional
    public ServiceRequest assignTechnician(
            int id, int technicianId, JwtIdentity actor, String authorization) {
        var request = lockForProvider(id, actor);
        var current = request.getStatus().getStatus();
        if (current == IN_PROGRESS && request.isAssignedToTechnician(technicianId)) {
            return request;
        }
        requireState(current == ACCEPTED);
        var name = references.verifyTechnician(actor.userId(), technicianId, authorization);
        request.assignTechnician(technicianId, name);
        return request;
    }

    @Transactional
    public void delete(int id, JwtIdentity actor) {
        var request = lockForRequester(id, actor);
        var state = request.getStatus().getStatus();
        requireState(state == COMPLETED || state == REJECTED || state == CANCELED);
        request.markDeleted();
    }

    @Transactional
    ServiceRequest lockForProvider(int id, JwtIdentity actor) {
        if (!"Provider".equals(actor.role())) {
            throw notFound();
        }
        return requests.findForUpdateByIdAndAssignedToValueAndDeletedFalse(id, actor.userId())
                .orElseThrow(ServiceRequests::notFound);
    }

    private ServiceRequest lockForRequester(int id, JwtIdentity actor) {
        if (!"Owner".equals(actor.role())) {
            throw notFound();
        }
        return requests.findForUpdateByIdAndRequesterIdValueAndDeletedFalse(id, actor.userId())
                .orElseThrow(ServiceRequests::notFound);
    }

    private static void requireActor(JwtIdentity actor, String role, int id) {
        if (!role.equals(actor.role()) || id != actor.userId()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private static void requireState(boolean permitted) {
        if (!permitted) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Invalid request status for this operation");
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
