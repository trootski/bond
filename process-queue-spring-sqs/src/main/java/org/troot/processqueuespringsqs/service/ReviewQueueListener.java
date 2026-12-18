package org.troot.processqueuespringsqs.service;

import io.awspring.cloud.sqs.annotation.SqsListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.troot.processqueuespringsqs.boundary.BondMovieMetadataResponse;
import org.troot.processqueuespringsqs.boundary.BondMovieReviewUpdate;
import org.troot.processqueuespringsqs.boundary.CreateBondMoviePayload;

@Service
public class ReviewQueueListener {

    private static final Logger log = LoggerFactory.getLogger(ReviewQueueListener.class);

    private final MovieMetadataClient movieMetadataClient;
    private final BondMovieApiClient bondMovieApiClient;

    public ReviewQueueListener(
            MovieMetadataClient movieMetadataClient,
            BondMovieApiClient bondMovieApiClient) {
        this.movieMetadataClient = movieMetadataClient;
        this.bondMovieApiClient = bondMovieApiClient;
    }

    @SqsListener("${app.sqs.queueName}")
    public void onReviewUpdate(BondMovieReviewUpdate reviewUpdate) {
        if (reviewUpdate == null || reviewUpdate.getTitle() == null || reviewUpdate.getTitle().isBlank()) {
            log.warn("Ignoring SQS message with missing title");
            return;
        }

        BondMovieMetadataResponse metadata = movieMetadataClient.getMetadata(reviewUpdate.getTitle());

        CreateBondMoviePayload payload = new CreateBondMoviePayload();
        payload.setCatalogOrder(reviewUpdate.getCatalogOrder());
        payload.setTitle(reviewUpdate.getTitle());
        payload.setReview(reviewUpdate.getReview());
        payload.setMovieType("movie");

        if (metadata != null) {
            payload.setImdbId(metadata.getImdbId());
            payload.setPoster(metadata.getPoster());
            payload.setRuntime(metadata.getRuntime());
            payload.setSynopsis(metadata.getSynopsis());
            payload.setYear(metadata.getYear());
        }

        log.info("Setting bond movie '{}'", payload.getTitle());
        bondMovieApiClient.putMovie(payload);
    }
}
