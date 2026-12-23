const { LRUCache } = require('lru-cache');

const { getMovieMetadata: omdb } = require('../omdb');
const { getMovieMetadata: tmdb } = require('../tmdb');

const MAX_CACHED_MOVIES = 500;
const cache = new LRUCache({ max: MAX_CACHED_MOVIES });

const getMovie = async (ctx, next) => {
  const { config, logger } = ctx;
  const movieTitle = ctx.params.title;

  let movieMetadata = cache.get(movieTitle);
  if (movieMetadata) {
    logger.info({ msg: `Cache data received for ${movieTitle}.`, data: movieMetadata });
  } else {
    const store = config.get('app:movie_meta_store') === 'tmdb' ? 'tmdb' : 'omdb';
    logger.info({ msg: store });
    const getMovieMetadata = (store === 'tmdb' ? tmdb : omdb)({ config, logger });
    movieMetadata = await getMovieMetadata(movieTitle);
    cache.set(movieTitle, movieMetadata, {
      ttl: config.get('app:cache_expiry_timeout') * 1000,
    });
  }
  ctx.response.status = 200;
  ctx.response.body = { ...movieMetadata, type: 'movie' };
  await next();
};

module.exports = getMovie;
