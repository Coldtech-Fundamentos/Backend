package com.frigora.frigoraplatform.servicerequests.interfaces.rest.resources;

import com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.ServiceRequestPriority.EServiceRequestPriority;
import com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.ServiceRequestType.EServiceRequestType;

public record AvailableServiceRequestResource(
        int id, EServiceRequestType type, EServiceRequestPriority priority) {}
