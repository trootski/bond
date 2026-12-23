const createKafkaProducer = require('./kafka.js');
const createSqsProducer = require('./sqs.js');

const producers = {
  kafka: createKafkaProducer,
  sqs: createSqsProducer,
};

const getQueueProfile = ({ queues, env }) => {
  if (env.REVIEW_QUEUE) return env.REVIEW_QUEUE;
  const active = (env.COMPOSE_PROFILES || '')
    .split(',')
    .map(profile => profile.trim())
    .filter(profile => Object.hasOwn(queues, profile));
  if (active.length !== 1) {
    throw new Error(`Expected one queue profile in COMPOSE_PROFILES but found ${active.length}. Set REVIEW_QUEUE to one of: ${Object.keys(queues).join(', ')}`);
  }
  return active[0];
};

const createProducer = ({ config, env = process.env }) => {
  const queues = config.get('queues');
  const profile = getQueueProfile({ queues, env });
  if (!Object.hasOwn(queues, profile)) {
    throw new Error(`Unknown queue "${profile}". Use one of: ${Object.keys(queues).join(', ')}`);
  }
  const { broker, name } = queues[profile];
  return { ...producers[broker]({ config, name }), broker, name, profile };
};

module.exports = { createProducer };
