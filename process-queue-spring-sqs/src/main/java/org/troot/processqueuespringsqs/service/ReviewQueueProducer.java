package org.troot.processqueuespringsqs.service;

import io.awspring.cloud.sqs.operations.SqsTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.troot.processqueuespringsqs.boundary.BondMovieReviewUpdate;

@Service
public class ReviewQueueProducer {

    private static final Logger log = LoggerFactory.getLogger(ReviewQueueProducer.class);

    private final SqsTemplate sqsTemplate;
    private final String queueName;

    public ReviewQueueProducer(
            SqsTemplate sqsTemplate,
            @Value("${app.sqs.queueName}") String queueName) {
        this.sqsTemplate = sqsTemplate;
        this.queueName = queueName;
    }

    public void enqueue(BondMovieReviewUpdate reviewUpdate) {
        sqsTemplate.send(to -> to.queue(queueName).payload(reviewUpdate));
        log.info("Enqueued review update for '{}' to SQS queue '{}'", reviewUpdate.getTitle(), queueName);
    }
}
