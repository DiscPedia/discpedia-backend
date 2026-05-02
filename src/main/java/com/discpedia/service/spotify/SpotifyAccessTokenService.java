package com.discpedia.service.spotify;

import com.discpedia.config.SpotifyProperties;
import com.discpedia.exception.SpotifyApiException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.annotation.PostConstruct;
import java.time.Clock;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Service
public class SpotifyAccessTokenService {

	private static final Logger log = LoggerFactory.getLogger(SpotifyAccessTokenService.class);
	private static final long EXPIRY_SKEW_SECONDS = 60;

	private final RestClient restClient;

	private final SpotifyProperties properties;
	private final Clock clock;

	private CachedToken cachedToken;

	public SpotifyAccessTokenService(
			@Qualifier("spotifyTokenRestClient") RestClient restClient,
			SpotifyProperties properties,
			Clock clock) {
		this.restClient = restClient;
		this.properties = properties;
		this.clock = clock;
	}

	@PostConstruct
	void validateConfig() {
		if (isBlank(properties.getClientId()) || isBlank(properties.getClientSecret())) {
			throw new IllegalStateException("SPOTIFY_CLIENT_ID and SPOTIFY_CLIENT_SECRET are required");
		}
	}

	public synchronized String accessToken() {
		if (cachedToken != null && cachedToken.isValid(clock.instant())) {
			return cachedToken.value();
		}

		SpotifyTokenResponse response = fetchToken();
		if (response == null) {
			log.warn("spotify_token_response_empty endpoint={}", properties.getTokenUrl());
			throw new SpotifyApiException(HttpStatus.BAD_GATEWAY, "Spotify access token response is empty");
		}
		Instant expiresAt = clock.instant().plusSeconds(Math.max(0, response.expiresIn() - EXPIRY_SKEW_SECONDS));
		cachedToken = new CachedToken(response.accessToken(), expiresAt);
		return cachedToken.value();
	}

	public synchronized void clear() {
		cachedToken = null;
	}

	private SpotifyTokenResponse fetchToken() {
		MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
		body.add("grant_type", "client_credentials");

		try {
			return restClient.post()
					.uri(properties.getTokenUrl())
					.headers(headers -> headers.setBasicAuth(properties.getClientId(), properties.getClientSecret()))
					.contentType(MediaType.APPLICATION_FORM_URLENCODED)
					.body(body)
					.retrieve()
					.body(SpotifyTokenResponse.class);
		} catch (RestClientResponseException ex) {
			log.warn(
					"spotify_token_request_failed status={} endpoint={}",
					ex.getStatusCode().value(),
					properties.getTokenUrl(),
					ex);
			throw new SpotifyApiException(ex.getStatusCode(), "Spotify access token request failed", ex);
		}
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private record CachedToken(String value, Instant expiresAt) {

		boolean isValid(Instant now) {
			return value != null && now.isBefore(expiresAt);
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record SpotifyTokenResponse(
			@JsonProperty("access_token") String accessToken,
			@JsonProperty("token_type") String tokenType,
			@JsonProperty("expires_in") long expiresIn) {

		public SpotifyTokenResponse {
			if (accessToken == null || accessToken.isBlank()) {
				log.warn("spotify_token_response_missing_access_token");
				throw new SpotifyApiException(HttpStatus.BAD_GATEWAY, "Spotify access token response is missing access_token");
			}
		}
	}
}
