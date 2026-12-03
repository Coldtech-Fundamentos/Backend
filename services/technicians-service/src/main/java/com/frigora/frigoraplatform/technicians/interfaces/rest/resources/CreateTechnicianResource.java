package com.frigora.frigoraplatform.technicians.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTechnicianResource(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 255) String specialty,
        @NotBlank @Size(max = 255) String phone,
        Integer providerId) {}
