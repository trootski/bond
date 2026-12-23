#!/usr/bin/env node

const config = require('nconf');

const { createProducer } = require('./producer/index.js');

config.file('./config/config.json');

(async () => {
  const review = JSON.parse(process.argv[2]);
  const producer = createProducer({ config });
  try {
    await producer.publish(review);
    console.log(`Published "${review.title}" to ${producer.broker} queue ${producer.name}`);
  } finally {
    await producer.close();
  }
})();
