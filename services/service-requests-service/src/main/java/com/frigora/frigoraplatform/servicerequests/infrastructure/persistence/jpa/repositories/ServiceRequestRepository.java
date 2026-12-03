package com.frigora.frigoraplatform.servicerequests.infrastructure.persistence.jpa.repositories;

import com.frigora.frigoraplatform.servicerequests.domain.model.aggregates.ServiceRequest;
import com.frigora.frigoraplatform.servicerequests.domain.model.valueobjects.ServiceRequestStatus.EServiceRequestStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ServiceRequest> findForUpdateByIdAndDeletedFalse(int id);

    List<ServiceRequest> findAllByAssignedToValueAndStatusStatusAndDeletedFalseOrderByIdDesc(
            int providerId, EServiceRequestStatus status);

    Optional<ServiceRequest> findByIdAndRequesterIdValueAndDeletedFalse(int id, int requesterId);

    Optional<ServiceRequest> findByIdAndAssignedToValueAndDeletedFalse(int id, int providerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ServiceRequest> findForUpdateByIdAndRequesterIdValueAndDeletedFalse(
            int id, int requesterId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ServiceRequest> findForUpdateByIdAndAssignedToValueAndDeletedFalse(
            int id, int providerId);

    List<ServiceRequest> findAllByRequesterIdValueAndDeletedFalse(int requesterId);

    List<ServiceRequest> findAllByAssignedToValueAndDeletedFalse(int providerId);

    List<ServiceRequest> findAllByAssignedToValueAndStatusStatusAndDeletedFalse(
            int providerId, EServiceRequestStatus status);
}
