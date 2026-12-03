package com.frigora.frigoraplatform.feedback.infrastructure.persistence.jpa.repositories;

import com.frigora.frigoraplatform.feedback.domain.model.aggregates.Review;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Integer> {
    Optional<Review> findByIdAndRequesterId(int id, int requesterId);

    Optional<Review> findByIdAndProviderId(int id, int providerId);

    List<Review> findAllByRequesterId(int requesterId);

    List<Review> findAllByProviderId(int providerId);

    List<Review> findAllByRequesterIdAndServiceRequestId(int requesterId, int serviceRequestId);

    List<Review> findAllByProviderIdAndServiceRequestId(int providerId, int serviceRequestId);
}
