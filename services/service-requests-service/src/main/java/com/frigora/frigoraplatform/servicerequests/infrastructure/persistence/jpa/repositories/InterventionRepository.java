package com.frigora.frigoraplatform.servicerequests.infrastructure.persistence.jpa.repositories;

import com.frigora.frigoraplatform.servicerequests.domain.model.aggregates.Intervention;
import com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.InterventionStatus;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InterventionRepository extends JpaRepository<Intervention, Integer> {
    @EntityGraph(attributePaths = "photoUrls")
    Optional<Intervention> findOneById(int id);

    @EntityGraph(attributePaths = "photoUrls")
    List<Intervention> findAllByServiceRequestIdValue(int serviceRequestId);

    boolean existsByServiceRequestIdValueAndTechnicianIdValueAndStatus(
            int serviceRequestId, int technicianId, InterventionStatus status);
}
