package com.frigora.frigoraplatform.servicerequests.application.internal;

import static com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.ServiceRequestStatus.EServiceRequestStatus.IN_PROGRESS;

import com.frigora.frigoraplatform.servicerequests.domain.model.aggregates.Intervention;
import com.frigora.frigoraplatform.servicerequests.domain.model.commands.RecordInterventionCommand;
import com.frigora.frigoraplatform.servicerequests.infrastructure.persistence.jpa.repositories.InterventionRepository;
import com.frigora.frigoraplatform.shared.infrastructure.security.JwtIdentity;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class Interventions {
    private final InterventionRepository interventions;
    private final ServiceRequests requests;

    @Transactional
    public Intervention record(RecordInterventionCommand command, JwtIdentity actor) {
        var request = requests.lockForProvider(command.serviceRequestId(), actor);
        if (request.getStatus().getStatus() != IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Request must be in progress");
        }
        if (!request.isAssignedToTechnician(command.technicianId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Technician is not assigned to this request");
        }
        if (command.endTime() != null && command.endTime().isBefore(command.startTime())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "End time precedes start time");
        }
        return interventions.save(
                new Intervention(
                        command.serviceRequestId(),
                        command.technicianId(),
                        command.summary(),
                        command.startTime(),
                        command.endTime(),
                        command.photoUrls()));
    }

    @Transactional(readOnly = true)
    public Intervention get(int id, JwtIdentity actor) {
        var intervention =
                interventions
                        .findOneById(id)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        requests.get(intervention.getServiceRequestId().getValue(), actor);
        return intervention;
    }

    @Transactional(readOnly = true)
    public List<Intervention> byRequest(int requestId, JwtIdentity actor) {
        requests.get(requestId, actor);
        return interventions.findAllByServiceRequestIdValue(requestId);
    }
}
