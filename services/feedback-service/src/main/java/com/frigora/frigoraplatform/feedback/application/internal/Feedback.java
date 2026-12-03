package com.frigora.frigoraplatform.feedback.application.internal;

import com.frigora.frigoraplatform.feedback.domain.model.aggregates.Review;
import com.frigora.frigoraplatform.feedback.infrastructure.http.RequestParticipationClient;
import com.frigora.frigoraplatform.feedback.infrastructure.persistence.jpa.repositories.ReviewRepository;
import com.frigora.frigoraplatform.shared.infrastructure.security.JwtIdentity;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class Feedback {
    private final ReviewRepository reviews;
    private final RequestParticipationClient requests;

    public Review create(
            int requestId,
            int technicianId,
            int rating,
            String comment,
            JwtIdentity actor,
            String authorization) {
        if (!"Owner".equals(actor.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        int providerId =
                requests.providerForReview(requestId, technicianId, actor.userId(), authorization);
        return reviews.save(
                new Review(requestId, technicianId, actor.userId(), providerId, rating, comment));
    }

    public Optional<Review> get(int id, JwtIdentity actor) {
        return "Owner".equals(actor.role())
                ? reviews.findByIdAndRequesterId(id, actor.userId())
                : reviews.findByIdAndProviderId(id, actor.userId());
    }

    public List<Review> list(JwtIdentity actor) {
        return "Owner".equals(actor.role())
                ? reviews.findAllByRequesterId(actor.userId())
                : reviews.findAllByProviderId(actor.userId());
    }

    public List<Review> byRequest(int requestId, JwtIdentity actor) {
        return "Owner".equals(actor.role())
                ? reviews.findAllByRequesterIdAndServiceRequestId(actor.userId(), requestId)
                : reviews.findAllByProviderIdAndServiceRequestId(actor.userId(), requestId);
    }
}
