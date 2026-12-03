package com.frigora.frigoraplatform.monitoring.domain.services;

import com.frigora.frigoraplatform.monitoring.domain.model.aggregates.Alert;
import com.frigora.frigoraplatform.monitoring.domain.model.queries.GetAlertByIdQuery;
import com.frigora.frigoraplatform.monitoring.domain.model.queries.GetAllAlertsByEquipmentIdQuery;
import com.frigora.frigoraplatform.monitoring.domain.model.queries.GetAllAlertsByTenantIdQuery;

import java.util.List;
import java.util.Optional;

public interface AlertQueryService {
    Optional<Alert> getById(GetAlertByIdQuery query);

    List<Alert> getAllByEquipmentId(GetAllAlertsByEquipmentIdQuery query);

    List<Alert> getAllByTenantId(GetAllAlertsByTenantIdQuery query);
}
