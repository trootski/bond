const { setTimeout: sleep } = require('timers/promises');

const INITIAL_RETRY_MS = 1000;
const MAX_RETRY_MS = 30000;

// Sends one review at a time and retries until it succeeds. Pending reviews are
// keyed by title so a retry never overwrites a newer version of the same review.
const createReviewQueue = ({ logger, producer }) => {
  const pending = new Map();
  let running = false;

  const run = async () => {
    if (running) return;
    running = true;
    let retryMs = INITIAL_RETRY_MS;
    while (pending.size > 0) {
      const [title, review] = pending.entries().next().value;
      pending.delete(title);
      try {
        await producer.publish(review);
        logger.info({ type: 'REVIEW_PUBLISHED', title, queue: producer.name });
        retryMs = INITIAL_RETRY_MS;
      } catch (err) {
        logger.error({ type: 'REVIEW_PUBLISH_ERROR', title, retryMs, err });
        if (!pending.has(title)) pending.set(title, review);
        await sleep(retryMs);
        retryMs = Math.min(retryMs * 2, MAX_RETRY_MS);
      }
    }
    running = false;
  };

  return {
    add: review => {
      pending.set(review.title, review);
      run();
    },
  };
};

module.exports = { createReviewQueue };
