const { createTopic, getConsumer } = require('../kafka/kafka.js');
const { getMovieMetadataDBData } = require('./movie-metadata.js');
const { setBondMovieAPI } = require('./bond-movie-api.js');

const connectAndCreateTopic = async ({ config, logger }) => {
  do {
    try {
      const isTopicAvailable = await createTopic({config, logger});
      if (isTopicAvailable) {
        logger.info({msg: 'Topic already exists'});
      } else {
        logger.info({msg: `Created topic: ${config.get('kafka:bond_topic')}`});
      }
      break;
    } catch (err) {
      logger.error({ type: 'INITIAL_CONNECTION', err });
      throw err;
    }
  } while (true);
};

const parseReview = ({ logger, message }) => {
  try {
    const review = JSON.parse(message.value);
    if (review?.title) return review;
    logger.error({ type: 'CONSUMER_MESSAGE_NO_TITLE' });
  } catch (err) {
    logger.error({ type: 'CONSUMER_MESSAGE_JSON', err });
  }
  return null;
};

const startQueueListener = async ({ config, logger }) => {
  const getMovieMetadata = getMovieMetadataDBData({ config, logger });
  const setBondMovie = setBondMovieAPI({ config, logger });
  const consumer = getConsumer(config);

  await consumer.connect();
  await consumer.subscribe({
    topic: config.get('kafka:bond_topic'),
    fromBeginning: true,
  });
  await consumer.run({
    // Errors thrown here make kafkajs retry the message instead of losing it.
    eachMessage: async ({ heartbeat, message }) => {
      const review = parseReview({ logger, message });
      if (!review) return;
      const movieMetadata = await getMovieMetadata(review.title, { heartbeat });

      logger.info({ type: 'CONSUMER_RECEIVE', msg: `Setting bond movie '${review.title}'` });
      try {
        await setBondMovie({ ...review, movie_type: 'movie', ...movieMetadata });
      } catch (err) {
        logger.error({ type: 'CONSUMER_PUT_MOVIE', err });
        throw err;
      }
    },
  });
};

module.exports = {
  connectAndCreateTopic,
  startQueueListener,
};
