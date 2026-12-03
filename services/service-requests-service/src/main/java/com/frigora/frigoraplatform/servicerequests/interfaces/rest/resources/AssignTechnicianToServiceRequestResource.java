package com.frigora.frigoraplatform.servicerequests.interfaces.rest.resources;

import jakarta.validation.constraints.Positive;

public record AssignTechnicianToServiceRequestResource(@Positive int technicianId) {}
