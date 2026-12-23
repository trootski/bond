const { Kafka, logLevel } = require('kafkajs');

const createKafkaProducer = ({ config, name }) => {
  const producer = new Kafka({
    brokers: [config.get('kafka:url')],
    clientId: config.get('kafka:client_id'),
    logLevel: logLevel.ERROR,
  }).producer();

  return {
    close: () => producer.disconnect(),
    publish: async review => {
      await producer.connect();
      await producer.send({
        topic: name,
        messages: [{ key: 'reviewData', value: JSON.stringify(review) }],
      });
    },
  };
};

module.exports = createKafkaProducer;
