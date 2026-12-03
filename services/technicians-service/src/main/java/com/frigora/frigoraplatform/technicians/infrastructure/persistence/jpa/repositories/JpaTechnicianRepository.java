package com.frigora.frigoraplatform.technicians.infrastructure.persistence.jpa.repositories;

import com.frigora.frigoraplatform.technicians.domain.model.aggregates.Technician;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface JpaTechnicianRepository extends JpaRepository<Technician, Integer> {
    List<Technician> findAllByProviderId(int providerId);

    Optional<Technician> findByIdAndProviderId(int id, int providerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Technician> findForUpdateByIdAndProviderId(int id, int providerId);
}
