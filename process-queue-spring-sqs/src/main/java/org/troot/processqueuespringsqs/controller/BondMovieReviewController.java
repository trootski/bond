package org.troot.processqueuespringsqs.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.troot.processqueuespringsqs.boundary.BondMovieReviewUpdate;
import org.troot.processqueuespringsqs.service.ReviewQueueProducer;

@RestController
public class BondMovieReviewController {

    private final ReviewQueueProducer reviewQueueProducer;

    public BondMovieReviewController(ReviewQueueProducer reviewQueueProducer) {
        this.reviewQueueProducer = reviewQueueProducer;
    }

    @PostMapping("/v1/bond-movie-events/review-updates/enqueue")
    public ResponseEntity<Void> enqueueReviewUpdate(@RequestBody BondMovieReviewUpdate reviewUpdate) {
        reviewQueueProducer.enqueue(reviewUpdate);
        return ResponseEntity.noContent().build();
    }
}
