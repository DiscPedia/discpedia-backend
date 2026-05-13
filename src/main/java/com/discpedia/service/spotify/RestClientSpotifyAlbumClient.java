package com.discpedia.service.spotify;

import com.discpedia.dto.spotify.SpotifyAlbumResponse;
import com.discpedia.dto.spotify.SpotifyAlbumSearchResponse;
import com.discpedia.dto.spotify.SpotifyArtistResponse;
import com.discpedia.dto.spotify.SpotifyImageResponse;
import com.discpedia.exception.SpotifyApiException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class RestClientSpotifyAlbumClient implements SpotifyAlbumClient {

	private static final Logger log = LoggerFactory.getLogger(RestClientSpotifyAlbumClient.class);
	private static final String ALBUM_TYPE = "album";
	private static final int MAX_ATTEMPTS = 3;

	private final RestClient restClient;

	private final SpotifyAccessTokenService tokenService;

	public RestClientSpotifyAlbumClient(
			@Qualifier("spotifyApiRestClient") RestClient restClient,
			SpotifyAccessTokenService tokenService) {
		this.restClient = restClient;
		this.tokenService = tokenService;
	}

	@Override
	public SpotifyAlbumSearchResponse searchAlbums(String query, String market, int limit, int offset) {
		return searchAlbums(query, market, limit, offset, 1);
	}

	@Override
	public SpotifyAlbumResponse getAlbum(String albumId, String market) {
		return getAlbum(albumId, market, 1);
	}

	private SpotifyAlbumSearchResponse searchAlbums(String query, String market, int limit, int offset, int attempt) {
		try {
			SpotifySearchApiResponse response = restClient.get()
					.uri(uriBuilder -> uriBuilder
							.path("/search")
							.queryParam("q", query)
							.queryParam("type", ALBUM_TYPE)
							.queryParam("market", market)
							.queryParam("limit", limit)
							.queryParam("offset", offset)
							.build())
					.headers(headers -> headers.setBearerAuth(tokenService.accessToken()))
					.retrieve()
					.body(SpotifySearchApiResponse.class);
			if (response == null) {
				log.warn(
						"spotify_album_search_response_empty queryLength={} market={} limit={} offset={} attempt={}",
						query.length(),
						market,
						limit,
						offset,
						attempt);
				throw new SpotifyApiException(HttpStatus.BAD_GATEWAY, "Spotify album search response is empty");
			}
			return response.toAlbumSearchResponse();
		} catch (RestClientResponseException ex) {
			if (ex.getStatusCode().value() == HttpStatus.UNAUTHORIZED.value() && attempt == 1) {
				log.warn(
						"spotify_album_search_unauthorized_retrying status={} queryLength={} market={} limit={} offset={} attempt={} responseBody={}",
						ex.getStatusCode().value(),
						query.length(),
						market,
						limit,
						offset,
						attempt,
						sanitizedResponseBody(ex),
						ex);
				tokenService.clear();
				return searchAlbums(query, market, limit, offset, attempt + 1);
			}
			if (shouldRetry(ex.getStatusCode()) && attempt < MAX_ATTEMPTS) {
				Duration delay = retryDelay(ex, attempt);
				log.warn(
						"spotify_album_search_retrying status={} delayMs={} queryLength={} market={} limit={} offset={} attempt={} responseBody={}",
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
				return searchAlbums(query, market, limit, offset, attempt + 1);
			}
			log.warn(
					"spotify_album_search_failed status={} queryLength={} market={} limit={} offset={} attempt={} responseBody={}",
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
					"Spotify album search request failed: " + sanitizedResponseBody(ex),
					ex);
		}
	}

	private SpotifyAlbumResponse getAlbum(String albumId, String market, int attempt) {
		try {
			SpotifyAlbumObject response = restClient.get()
					.uri(uriBuilder -> uriBuilder
							.path("/albums/{albumId}")
							.queryParam("market", market)
							.build(albumId))
					.headers(headers -> headers.setBearerAuth(tokenService.accessToken()))
					.retrieve()
					.body(SpotifyAlbumObject.class);
			if (response == null) {
				log.warn(
						"spotify_album_detail_response_empty albumId={} market={} attempt={}",
						albumId,
						market,
						attempt);
				throw new SpotifyApiException(HttpStatus.NOT_FOUND, "Spotify album detail response is empty");
			}
			return response.toResponse();
		} catch (RestClientResponseException ex) {
			if (ex.getStatusCode().value() == HttpStatus.UNAUTHORIZED.value() && attempt == 1) {
				log.warn(
						"spotify_album_detail_unauthorized_retrying status={} albumId={} market={} attempt={} responseBody={}",
						ex.getStatusCode().value(),
						albumId,
						market,
						attempt,
						sanitizedResponseBody(ex),
						ex);
				tokenService.clear();
				return getAlbum(albumId, market, attempt + 1);
			}
			if (shouldRetry(ex.getStatusCode()) && attempt < MAX_ATTEMPTS) {
				Duration delay = retryDelay(ex, attempt);
				log.warn(
						"spotify_album_detail_retrying status={} delayMs={} albumId={} market={} attempt={} responseBody={}",
						ex.getStatusCode().value(),
						delay.toMillis(),
						albumId,
						market,
						attempt,
						sanitizedResponseBody(ex),
						ex);
				sleep(delay);
				return getAlbum(albumId, market, attempt + 1);
			}
			log.warn(
					"spotify_album_detail_failed status={} albumId={} market={} attempt={} responseBody={}",
					ex.getStatusCode().value(),
					albumId,
					market,
					attempt,
					sanitizedResponseBody(ex),
					ex);
			throw new SpotifyApiException(
					ex.getStatusCode(),
					"Spotify album detail request failed: " + sanitizedResponseBody(ex),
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
			log.warn("spotify_album_search_retry_interrupted", ex);
			throw new SpotifyApiException(HttpStatus.SERVICE_UNAVAILABLE, "Spotify album search retry interrupted", ex);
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
	record SpotifySearchApiResponse(SpotifyAlbumPage albums) {

		SpotifyAlbumSearchResponse toAlbumSearchResponse() {
			SpotifyAlbumPage page = albums == null ? SpotifyAlbumPage.empty() : albums;
			return page.toResponse();
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record SpotifyAlbumPage(
			int limit,
			int offset,
			int total,
			String next,
			String previous,
			List<SpotifyAlbumObject> items) {

		static SpotifyAlbumPage empty() {
			return new SpotifyAlbumPage(0, 0, 0, null, null, List.of());
		}

		SpotifyAlbumSearchResponse toResponse() {
			List<SpotifyAlbumResponse> albums = items == null
					? List.of()
					: items.stream().map(SpotifyAlbumObject::toResponse).toList();
			return new SpotifyAlbumSearchResponse(limit, offset, total, next, previous, albums);
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record SpotifyAlbumObject(
			String id,
			String name,
			@JsonProperty("album_type") String albumType,
			@JsonProperty("total_tracks") int totalTracks,
			@JsonProperty("release_date") String releaseDate,
			@JsonProperty("release_date_precision") String releaseDatePrecision,
			@JsonProperty("external_urls") Map<String, String> externalUrls,
			String uri,
			List<SpotifyImageObject> images,
			List<SpotifyArtistObject> artists) {

		SpotifyAlbumResponse toResponse() {
			return new SpotifyAlbumResponse(
					id,
					name,
					albumType,
					totalTracks,
					releaseDate,
					releaseDatePrecision,
					externalUrls == null ? null : externalUrls.get("spotify"),
					uri,
					images == null ? List.of() : images.stream().map(SpotifyImageObject::toResponse).toList(),
					artists == null ? List.of() : artists.stream().map(SpotifyArtistObject::toResponse).toList());
		}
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

	@JsonIgnoreProperties(ignoreUnknown = true)
	record SpotifyArtistObject(
			String id,
			String name,
			@JsonProperty("external_urls") Map<String, String> externalUrls,
			String uri) {

		SpotifyArtistResponse toResponse() {
			return new SpotifyArtistResponse(id, name, externalUrls == null ? null : externalUrls.get("spotify"), uri);
		}
	}
}
