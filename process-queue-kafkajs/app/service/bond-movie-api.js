const putBondMovie = ({ config, logger }) => async data => {
  const response = await fetch(`${config.get('app:bond_movies_api_url')}/v1/bond-movies/${encodeURIComponent(data.title)}`, {
    body: JSON.stringify(data),
    headers: {
      'Content-Type': 'application/json'
    },
    method: 'PUT',
  }).catch(err => {
    // fetch rejects with a TypeError, which kafkajs treats as fatal instead of retrying.
    throw new Error(`Could not reach the Bond Movies API for '${data.title}'`, { cause: err });
  });
  if (response.status >= 500) {
    throw new Error(`Bond Movies API returned ${response.status} for '${data.title}'`);
  }
  if (!response.ok) {
    logger.error({ type: 'CONSUMER_PUT_MOVIE_REJECTED', title: data.title, status: response.status });
  }
};

module.exports = {
  setBondMovieAPI: putBondMovie,
};
