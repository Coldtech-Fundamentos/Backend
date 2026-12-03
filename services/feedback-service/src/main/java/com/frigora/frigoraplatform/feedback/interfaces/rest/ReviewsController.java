package com.frigora.frigoraplatform.feedback.interfaces.rest;

import com.frigora.frigoraplatform.feedback.application.internal.Feedback;
import com.frigora.frigoraplatform.feedback.interfaces.rest.resources.CreateReviewResource;
import com.frigora.frigoraplatform.feedback.interfaces.rest.resources.ReviewResource;
import com.frigora.frigoraplatform.feedback.interfaces.rest.transform.ReviewResourceFromEntityAssembler;
import com.frigora.frigoraplatform.shared.infrastructure.security.JwtIdentity;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reviews")
@Tag(name = "Reviews")
@RequiredArgsConstructor
public class ReviewsController {
    private final Feedback feedback;

    @PostMapping
    public ResponseEntity<ReviewResource> createReview(
            @AuthenticationPrincipal JwtIdentity actor,
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION)
                    String authorization,
            @Valid @RequestBody CreateReviewResource resource) {
        var review =
                feedback.create(
                        resource.serviceRequestId(),
                        resource.technicianId(),
                        resource.rating(),
                        resource.comment(),
                        actor,
                        authorization);
        var created = ReviewResourceFromEntityAssembler.toResourceFromEntity(review);
        return ResponseEntity.created(URI.create("/api/v1/reviews/" + created.id())).body(created);
    }

    @GetMapping("/{reviewId}")
    public ResponseEntity<ReviewResource> getReviewById(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int reviewId) {
        return ResponseEntity.of(
                feedback.get(reviewId, actor)
                        .map(ReviewResourceFromEntityAssembler::toResourceFromEntity));
    }

    @GetMapping("/service-request/{serviceRequestId}")
    public List<ReviewResource> getReviewsByServiceRequestId(
            @AuthenticationPrincipal JwtIdentity actor, @PathVariable int serviceRequestId) {
        return feedback.byRequest(serviceRequestId, actor).stream()
                .map(ReviewResourceFromEntityAssembler::toResourceFromEntity)
                .toList();
    }

    @GetMapping
    public List<ReviewResource> getAllReviews(@AuthenticationPrincipal JwtIdentity actor) {
        return feedback.list(actor).stream()
                .map(ReviewResourceFromEntityAssembler::toResourceFromEntity)
                .toList();
    }
}
