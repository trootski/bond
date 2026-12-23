const config = require('nconf');
const logger = require('pino')().child({ app: 'PROCESS-QUEUE' });
const path = require('path');

const setup = require('./runner/setup.js');

config.file(path.join(__dirname, '../config/config.json'));

if (process.env.BOND_MOVIES_API_URL) {
  config.set('app:bond_movies_api_url', process.env.BOND_MOVIES_API_URL);
}

if (process.env.MOVIE_METADATA_API_URL) {
  config.set('app:movie_metadata_api_url', process.env.MOVIE_METADATA_API_URL);
}

logger.info({
  msg: `Starting up...\n\nSettings: ${JSON.stringify(config.get())}`,
});

setup({ config, logger }).catch(err => {
  logger.error({ type: 'SETUP_ERROR', err });
  process.exit(1);
});
