package com.frigora.frigoraplatform.monitoring.domain.repositories;

import com.frigora.frigoraplatform.monitoring.domain.model.aggregates.Alert;

import java.util.List;
import java.util.Optional;

public interface AlertRepository {
    List<Alert> findByTenantId(Long tenantId);

    Alert save(Alert alert);

    Optional<Alert> findByIdAndTenantId(Long id, Long tenantId);

    List<Alert> findByEquipmentIdAndTenantId(Long equipmentId, Long tenantId);

    long deleteByIdAndTenantId(Long id, Long tenantId);
}
