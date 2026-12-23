const { setTimeout: sleep } = require('timers/promises');

const REQUEST_TIMEOUT_MS = 10000;
const RETRY_DELAYS_MS = [1000, 2000, 4000, 8000];

// Retries are limited because the Metadata API also returns 500 for titles it cannot
// find. After the last attempt the review is saved without metadata. The heartbeat stops
// Kafka from replacing this consumer during slow retries.
const getMovieMetadataDBData = ({ config, logger }) => async (title, { heartbeat }) => {
  for (let attempt = 0; ; attempt += 1) {
    try {
      const response = await fetch(`${config.get('app:movie_metadata_api_url')}/api/v1/movies/${encodeURIComponent(title)}`, {
        signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS),
      });
      if (!response.ok) throw new Error(`Metadata API returned ${response.status}`);
      return await response.json();
    } catch (err) {
      logger.error({ type: 'CONSUMER_MOVIE_METADATA_RESP', title, attempt, err });
      if (attempt === RETRY_DELAYS_MS.length) return null;
      await sleep(RETRY_DELAYS_MS[attempt]);
      await heartbeat();
    }
  }
};

module.exports = {
  getMovieMetadataDBData,
};
