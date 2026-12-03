package com.frigora.frigoraplatform.servicerequests.interfaces.rest.resources;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public record RecordInterventionResource(
        @Positive int serviceRequestId,
        @Positive int technicianId,
        @Size(max = 255) String summary,
        @NotNull LocalDateTime startTime,
        LocalDateTime endTime,
        List<@NotNull @Size(max = 255) String> photoUrls) {}
