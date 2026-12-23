#!/usr/bin/env node

const fs = require('fs');
const config = require('nconf');
const logger = require('pino')().child({ app: 'WATCH_REVIEWS' });
const showdown = require('showdown');
const watch = require('glob-watcher');

const { createProducer } = require('./producer/index.js');
const { createReviewQueue } = require('./review-queue.js');

const converter = new showdown.Converter();

const getReviewHTML = fname => {
  const markdown = fs.readFileSync(
    `${config.get('app:base_fs_path')}/${config.get('app:storage_path')}${fname}`, 'utf8');
  return converter.makeHtml(markdown);
}

config.file(`./config/config.json`);

const producer = createProducer({ config });
const reviewQueue = createReviewQueue({ logger, producer });

logger.info({
  type: 'START',
  broker: producer.broker,
  queue: producer.name,
  queueProfile: producer.profile,
});

const filmMeta = require(`${config.get('app:base_fs_path')}/${config.get('app:film_meta_path')}`);

// Raw chokidar instance
const watcher = watch(['./storage/reviews/**/*'], { ignoreInitial: false });

const queueReview = reviewFileName => {
  const fName = reviewFileName.split('/').slice(-1).pop();
  const metaData = filmMeta.data.find(v => v.review === fName);
  if (!metaData) {
    logger.warn({ type: 'UNKNOWN_REVIEW_FILE', fName });
    return;
  }
  const { order: catalog_order, title } = metaData;
  const review = getReviewHTML(fName);
  if (!review) return;
  reviewQueue.add({ catalog_order, review, title });
};

watcher.on('change', queueReview);
watcher.on('add', queueReview);
