package com.frigora.frigoraplatform.servicerequests.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateServiceRequestResource(
        Integer requesterId,
        @Positive int siteId,
        @Positive int equipmentId,
        @PositiveOrZero Integer assignedTo,
        @Size(max = 255) String origin,
        @NotBlank String type,
        @NotBlank String priority,
        @Size(max = 255) String description) {}
