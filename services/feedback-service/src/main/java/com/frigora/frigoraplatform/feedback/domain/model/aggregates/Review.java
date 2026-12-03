package com.frigora.frigoraplatform.feedback.domain.model.aggregates;

import com.frigora.frigoraplatform.feedback.domain.model.valueobjects.ReviewRating;
import com.frigora.frigoraplatform.shared.domain.model.aggregates.AuditableAbstractAggregateRoot;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "reviews")
@Getter
@NoArgsConstructor
public class Review extends AuditableAbstractAggregateRoot<Review> {

    @Column(nullable = false)
    private int serviceRequestId;

    @Column(nullable = false)
    private int technicianId;

    @Column(nullable = false)
    private int requesterId;

    @Column(nullable = false)
    private int providerId;

    @Embedded
    @AttributeOverride(name = "value", column = @Column(name = "rating"))
    private ReviewRating rating;

    @Column(name = "comment", nullable = false)
    private String comment;

    public Review(
            int serviceRequestId,
            int technicianId,
            int requesterId,
            int providerId,
            int rating,
            String comment) {
        this.serviceRequestId = serviceRequestId;
        this.technicianId = technicianId;
        this.requesterId = requesterId;
        this.providerId = providerId;
        this.rating = new ReviewRating(rating);
        this.comment = comment;
    }
}
