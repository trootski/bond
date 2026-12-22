package org.troot.processqueuespringsqs.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.troot.processqueuespringsqs.boundary.BondMovieMetadataResponse;

@Service
public class MovieMetadataClient {

    private static final Logger log = LoggerFactory.getLogger(MovieMetadataClient.class);

    private final RestClient restClient;

    public MovieMetadataClient(
            RestClient.Builder restClientBuilder,
            @Value("${app.movieMetadataApiUrl}") String movieMetadataApiUrl) {
        this.restClient = restClientBuilder.baseUrl(movieMetadataApiUrl).build();
    }

    public BondMovieMetadataResponse getMetadata(String title) {
        try {
            return restClient.get()
                    .uri("/api/v1/movies/{title}", title)
                    .retrieve()
                    .body(BondMovieMetadataResponse.class);
        } catch (Exception e) {
            log.warn("Failed to fetch metadata for '{}': {}", title, e.getMessage());
            return null;
        }
    }
}
