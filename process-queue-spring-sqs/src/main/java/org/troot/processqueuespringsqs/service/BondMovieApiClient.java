package org.troot.processqueuespringsqs.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.troot.processqueuespringsqs.boundary.CreateBondMoviePayload;

@Service
public class BondMovieApiClient {

    private static final Logger log = LoggerFactory.getLogger(BondMovieApiClient.class);

    private final RestClient restClient;

    public BondMovieApiClient(
            RestClient.Builder restClientBuilder,
            @Value("${app.bondMoviesApiUrl}") String bondMoviesApiUrl) {
        this.restClient = restClientBuilder.baseUrl(bondMoviesApiUrl).build();
    }

    public void putMovie(CreateBondMoviePayload payload) {
        try {
            restClient.put()
                    .uri("/v1/bond-movies/{title}", payload.getTitle())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.error("Failed to persist bond movie '{}': {}", payload.getTitle(), e.getMessage(), e);
            throw e;
        }
    }
}
