package com.frigora.frigoraplatform.feedback.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateReviewResource(
        @Schema(description = "Associated service request identifier", example = "101") @Positive
                int serviceRequestId,
        @Schema(
                        description = "Identifier of the technician who performed the service",
                        example = "15")
                @Positive
                int technicianId,
        @Schema(description = "Service rating from 1 to 5", example = "5") @Min(1) @Max(5)
                int rating,
        @Schema(
                        description = "Additional feedback about the refrigeration service",
                        example = "The equipment is cooling correctly. Excellent service.")
                @NotNull
                @Size(max = 255)
                String comment) {}
