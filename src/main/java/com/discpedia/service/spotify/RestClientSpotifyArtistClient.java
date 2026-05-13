package com.discpedia.service.spotify;

import com.discpedia.dto.spotify.SpotifyArtistDetailResponse;
import com.discpedia.dto.spotify.SpotifyArtistSearchResponse;
import com.discpedia.dto.spotify.SpotifyImageResponse;
import com.discpedia.exception.SpotifyApiException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class RestClientSpotifyArtistClient implements SpotifyArtistClient {

	private static final Logger log = LoggerFactory.getLogger(RestClientSpotifyArtistClient.class);
	private static final String ARTIST_TYPE = "artist";
	private static final int MAX_ATTEMPTS = 3;

	private final RestClient restClient;
	private final SpotifyAccessTokenService tokenService;

	public RestClientSpotifyArtistClient(
			@Qualifier("spotifyApiRestClient") RestClient restClient,
			SpotifyAccessTokenService tokenService) {
		this.restClient = restClient;
		this.tokenService = tokenService;
	}

	@Override
	public SpotifyArtistSearchResponse searchArtists(String query, String market, int limit, int offset) {
		return searchArtists(query, market, limit, offset, 1);
	}

	private SpotifyArtistSearchResponse searchArtists(String query, String market, int limit, int offset, int attempt) {
		try {
			SpotifySearchApiResponse response = restClient.get()
					.uri(uriBuilder -> uriBuilder
							.path("/search")
							.queryParam("q", query)
							.queryParam("type", ARTIST_TYPE)
							.queryParam("market", market)
							.queryParam("limit", limit)
							.queryParam("offset", offset)
							.build())
					.headers(headers -> headers.setBearerAuth(tokenService.accessToken()))
					.retrieve()
					.body(SpotifySearchApiResponse.class);
			if (response == null) {
				log.warn(
						"spotify_artist_search_response_empty queryLength={} market={} limit={} offset={} attempt={}",
						query.length(),
						market,
						limit,
						offset,
						attempt);
				throw new SpotifyApiException(HttpStatus.BAD_GATEWAY, "Spotify artist search response is empty");
			}
			return response.toArtistSearchResponse();
		} catch (RestClientResponseException ex) {
			if (ex.getStatusCode().value() == HttpStatus.UNAUTHORIZED.value() && attempt == 1) {
				log.warn(
						"spotify_artist_search_unauthorized_retrying status={} queryLength={} market={} limit={} offset={} attempt={} responseBody={}",
						ex.getStatusCode().value(),
						query.length(),
						market,
						limit,
						offset,
						attempt,
						sanitizedResponseBody(ex),
						ex);
				tokenService.clear();
				return searchArtists(query, market, limit, offset, attempt + 1);
			}
			if (shouldRetry(ex.getStatusCode()) && attempt < MAX_ATTEMPTS) {
				Duration delay = retryDelay(ex, attempt);
				log.warn(
						"spotify_artist_search_retrying status={} delayMs={} queryLength={} market={} limit={} offset={} attempt={} responseBody={}",
						ex.getStatusCode().value(),
						delay.toMillis(),
						query.length(),
						market,
						limit,
						offset,
						attempt,
						sanitizedResponseBody(ex),
						ex);
				sleep(delay);
				return searchArtists(query, market, limit, offset, attempt + 1);
			}
			log.warn(
					"spotify_artist_search_failed status={} queryLength={} market={} limit={} offset={} attempt={} responseBody={}",
					ex.getStatusCode().value(),
					query.length(),
					market,
					limit,
					offset,
					attempt,
					sanitizedResponseBody(ex),
					ex);
			throw new SpotifyApiException(
					ex.getStatusCode(),
					"Spotify artist search request failed: " + sanitizedResponseBody(ex),
					ex);
		}
	}

	private static boolean shouldRetry(HttpStatusCode statusCode) {
		return statusCode.value() == HttpStatus.TOO_MANY_REQUESTS.value() || statusCode.is5xxServerError();
	}

	private static Duration retryDelay(RestClientResponseException ex, int attempt) {
		String retryAfter = ex.getResponseHeaders() == null ? null : ex.getResponseHeaders().getFirst("Retry-After");
		if (retryAfter != null && !retryAfter.isBlank()) {
			try {
				return Duration.ofSeconds(Long.parseLong(retryAfter));
			} catch (NumberFormatException ignored) {
			}
		}
		return Duration.ofMillis(100L * attempt);
	}

	private static void sleep(Duration duration) {
		try {
			Thread.sleep(duration.toMillis());
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			log.warn("spotify_artist_search_retry_interrupted", ex);
			throw new SpotifyApiException(HttpStatus.SERVICE_UNAVAILABLE, "Spotify artist search retry interrupted", ex);
		}
	}

	private static String sanitizedResponseBody(RestClientResponseException ex) {
		String responseBody = ex.getResponseBodyAsString();
		if (responseBody == null || responseBody.isBlank()) {
			return "";
		}
		return responseBody.replaceAll("\\s+", " ").trim();
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record SpotifySearchApiResponse(SpotifyArtistPage artists) {

		SpotifyArtistSearchResponse toArtistSearchResponse() {
			SpotifyArtistPage page = artists == null ? SpotifyArtistPage.empty() : artists;
			return page.toResponse();
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record SpotifyArtistPage(
			int limit,
			int offset,
			int total,
			String next,
			String previous,
			List<SpotifyArtistObject> items) {

		static SpotifyArtistPage empty() {
			return new SpotifyArtistPage(0, 0, 0, null, null, List.of());
		}

		SpotifyArtistSearchResponse toResponse() {
			List<SpotifyArtistDetailResponse> artists = items == null
					? List.of()
					: items.stream().map(SpotifyArtistObject::toResponse).toList();
			return new SpotifyArtistSearchResponse(limit, offset, total, next, previous, artists);
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record SpotifyArtistObject(
			String id,
			String name,
			@JsonProperty("external_urls") Map<String, String> externalUrls,
			String href,
			String uri,
			List<SpotifyImageObject> images,
			List<String> genres,
			Integer popularity,
			SpotifyFollowersObject followers) {

		SpotifyArtistDetailResponse toResponse() {
			return new SpotifyArtistDetailResponse(
					id,
					name,
					externalUrls == null ? null : externalUrls.get("spotify"),
					href,
					uri,
					images == null ? List.of() : images.stream().map(SpotifyImageObject::toResponse).toList(),
					genres == null ? List.of() : genres,
					popularity,
					followers == null ? null : followers.total());
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record SpotifyFollowersObject(Integer total) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record SpotifyImageObject(
			String url,
			Integer height,
			Integer width) {

		SpotifyImageResponse toResponse() {
			return new SpotifyImageResponse(url, height, width);
		}
	}
}
