const getMovieMetadataDBData = ({ config, logger }) => async title => {
  try {
    const response = await fetch(`${config.get('app:movie_metadata_api_url')}/api/v1/movies/${encodeURIComponent(title)}`);
    if (!response.ok) throw new Error(`Metadata API returned ${response.status}`);
    return await response.json();
  } catch (err) {
    logger.error({ type: 'CONSUMER_MOVIE_METADATA_RESP', title, err });
    return null;
  }
};

module.exports = {
  getMovieMetadataDBData,
};
