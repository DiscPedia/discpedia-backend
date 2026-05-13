package com.discpedia.service.spotify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.discpedia.dto.spotify.SpotifyAlbumResponse;
import com.discpedia.dto.spotify.SpotifyAlbumSearchResponse;
import com.discpedia.exception.SpotifyApiException;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RestClientSpotifyAlbumClientTests {

	@Test
	void searchesAlbumsWithClientCredentialsToken() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.spotify.com/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		SpotifyAccessTokenService tokenService = Mockito.mock(SpotifyAccessTokenService.class);
		when(tokenService.accessToken()).thenReturn("access-token");
		RestClientSpotifyAlbumClient client = new RestClientSpotifyAlbumClient(builder.build(), tokenService);

		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=album&market=KR&limit=5&offset=0"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
				.andExpect(queryParam("q", "iu"))
				.andExpect(queryParam("type", "album"))
				.andExpect(queryParam("market", "KR"))
				.andRespond(withSuccess(albumSearchJson(), MediaType.APPLICATION_JSON));

		SpotifyAlbumSearchResponse response = client.searchAlbums("iu", "KR", 5, 0);

		assertThat(response.limit()).isEqualTo(5);
		assertThat(response.offset()).isZero();
		assertThat(response.total()).isEqualTo(1);
		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).id()).isEqualTo("album-1");
		assertThat(response.items().get(0).albumType()).isEqualTo("album");
		assertThat(response.items().get(0).spotifyUrl()).isEqualTo("https://open.spotify.com/album/album-1");
		assertThat(response.items().get(0).images()).hasSize(1);
		assertThat(response.items().get(0).artists()).hasSize(1);
		server.verify();
	}

	@Test
	void clearsTokenAndRetriesOnceWhenUnauthorized() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.spotify.com/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		SpotifyAccessTokenService tokenService = Mockito.mock(SpotifyAccessTokenService.class);
		when(tokenService.accessToken()).thenReturn("expired-token", "new-token");
		RestClientSpotifyAlbumClient client = new RestClientSpotifyAlbumClient(builder.build(), tokenService);

		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=album&market=KR&limit=5&offset=0"))
				.andRespond(withStatus(HttpStatus.UNAUTHORIZED));
		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=album&market=KR&limit=5&offset=0"))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer new-token"))
				.andRespond(withSuccess(albumSearchJson(), MediaType.APPLICATION_JSON));

		SpotifyAlbumSearchResponse response = client.searchAlbums("iu", "KR", 5, 0);

		assertThat(response.total()).isEqualTo(1);
		verify(tokenService).clear();
		server.verify();
	}

	@Test
	void retriesRateLimitedRequestWithRetryAfterHeader() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.spotify.com/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		SpotifyAccessTokenService tokenService = Mockito.mock(SpotifyAccessTokenService.class);
		when(tokenService.accessToken()).thenReturn("access-token");
		RestClientSpotifyAlbumClient client = new RestClientSpotifyAlbumClient(builder.build(), tokenService);

		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=album&market=KR&limit=5&offset=0"))
				.andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).header("Retry-After", "0"));
		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=album&market=KR&limit=5&offset=0"))
				.andRespond(withSuccess(albumSearchJson(), MediaType.APPLICATION_JSON));

		SpotifyAlbumSearchResponse response = client.searchAlbums("iu", "KR", 5, 0);

		assertThat(response.total()).isEqualTo(1);
		server.verify();
	}

	@Test
	void retriesServerErrorWithBackoff() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.spotify.com/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		SpotifyAccessTokenService tokenService = Mockito.mock(SpotifyAccessTokenService.class);
		when(tokenService.accessToken()).thenReturn("access-token");
		RestClientSpotifyAlbumClient client = new RestClientSpotifyAlbumClient(builder.build(), tokenService);

		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=album&market=KR&limit=5&offset=0"))
				.andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=album&market=KR&limit=5&offset=0"))
				.andRespond(withSuccess(albumSearchJson(), MediaType.APPLICATION_JSON));

		SpotifyAlbumSearchResponse response = client.searchAlbums("iu", "KR", 5, 0);

		assertThat(response.total()).isEqualTo(1);
		server.verify();
	}

	@Test
	void getsAlbumDetailWithClientCredentialsToken() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.spotify.com/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		SpotifyAccessTokenService tokenService = Mockito.mock(SpotifyAccessTokenService.class);
		when(tokenService.accessToken()).thenReturn("access-token");
		RestClientSpotifyAlbumClient client = new RestClientSpotifyAlbumClient(builder.build(), tokenService);

		server.expect(requestTo("https://api.spotify.com/v1/albums/album-1?market=KR"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
				.andExpect(queryParam("market", "KR"))
				.andRespond(withSuccess(albumDetailJson(), MediaType.APPLICATION_JSON));

		SpotifyAlbumResponse response = client.getAlbum("album-1", "KR");

		assertThat(response.id()).isEqualTo("album-1");
		assertThat(response.name()).isEqualTo("Palette");
		assertThat(response.albumType()).isEqualTo("album");
		assertThat(response.totalTracks()).isEqualTo(10);
		assertThat(response.spotifyUrl()).isEqualTo("https://open.spotify.com/album/album-1");
		assertThat(response.images()).hasSize(1);
		assertThat(response.artists()).hasSize(1);
		server.verify();
	}

	@Test
	void clearsTokenAndRetriesAlbumDetailOnceWhenUnauthorized() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.spotify.com/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		SpotifyAccessTokenService tokenService = Mockito.mock(SpotifyAccessTokenService.class);
		when(tokenService.accessToken()).thenReturn("expired-token", "new-token");
		RestClientSpotifyAlbumClient client = new RestClientSpotifyAlbumClient(builder.build(), tokenService);

		server.expect(requestTo("https://api.spotify.com/v1/albums/album-1?market=KR"))
				.andRespond(withStatus(HttpStatus.UNAUTHORIZED));
		server.expect(requestTo("https://api.spotify.com/v1/albums/album-1?market=KR"))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer new-token"))
				.andRespond(withSuccess(albumDetailJson(), MediaType.APPLICATION_JSON));

		SpotifyAlbumResponse response = client.getAlbum("album-1", "KR");

		assertThat(response.id()).isEqualTo("album-1");
		verify(tokenService).clear();
		server.verify();
	}

	@Test
	void throwsSpotifyApiExceptionWhenAlbumDetailIsNotFound() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.spotify.com/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		SpotifyAccessTokenService tokenService = Mockito.mock(SpotifyAccessTokenService.class);
		when(tokenService.accessToken()).thenReturn("access-token");
		RestClientSpotifyAlbumClient client = new RestClientSpotifyAlbumClient(builder.build(), tokenService);

		server.expect(requestTo("https://api.spotify.com/v1/albums/missing-album?market=KR"))
				.andRespond(withStatus(HttpStatus.NOT_FOUND));

		assertThatThrownBy(() -> client.getAlbum("missing-album", "KR"))
				.isInstanceOf(SpotifyApiException.class)
				.extracting("statusCode")
				.isEqualTo(HttpStatus.NOT_FOUND);
		server.verify();
	}

	@Test
	void treatsEmptyAlbumDetailResponseAsNotFound() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.spotify.com/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		SpotifyAccessTokenService tokenService = Mockito.mock(SpotifyAccessTokenService.class);
		when(tokenService.accessToken()).thenReturn("access-token");
		RestClientSpotifyAlbumClient client = new RestClientSpotifyAlbumClient(builder.build(), tokenService);

		server.expect(requestTo("https://api.spotify.com/v1/albums/empty-album?market=KR"))
				.andRespond(withSuccess("", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> client.getAlbum("empty-album", "KR"))
				.isInstanceOf(SpotifyApiException.class)
				.extracting("statusCode")
				.isEqualTo(HttpStatus.NOT_FOUND);
		server.verify();
	}

	private static String albumSearchJson() {
		return """
				{
					"albums": {
						"href": "https://api.spotify.com/v1/search?query=iu&type=album&offset=0&limit=5",
						"limit": 5,
						"next": null,
						"offset": 0,
						"previous": null,
						"total": 1,
						"items": [
							{
								"album_type": "album",
								"total_tracks": 10,
								"external_urls": {
									"spotify": "https://open.spotify.com/album/album-1"
								},
								"id": "album-1",
								"images": [
									{
										"url": "https://i.scdn.co/image/cover",
										"height": 640,
										"width": 640
									}
								],
								"name": "Palette",
								"release_date": "2017-04-21",
								"release_date_precision": "day",
								"type": "album",
								"uri": "spotify:album:album-1",
								"artists": [
									{
										"external_urls": {
											"spotify": "https://open.spotify.com/artist/artist-1"
										},
										"id": "artist-1",
										"name": "IU",
										"type": "artist",
										"uri": "spotify:artist:artist-1"
									}
								]
							}
						]
					}
				}
				""";
	}

	private static String albumDetailJson() {
		return """
				{
					"album_type": "album",
					"total_tracks": 10,
					"external_urls": {
						"spotify": "https://open.spotify.com/album/album-1"
					},
					"id": "album-1",
					"images": [
						{
							"url": "https://i.scdn.co/image/cover",
							"height": 640,
							"width": 640
						}
					],
					"name": "Palette",
					"release_date": "2017-04-21",
					"release_date_precision": "day",
					"type": "album",
					"uri": "spotify:album:album-1",
					"artists": [
						{
							"external_urls": {
								"spotify": "https://open.spotify.com/artist/artist-1"
							},
							"id": "artist-1",
							"name": "IU",
							"type": "artist",
							"uri": "spotify:artist:artist-1"
						}
					]
				}
				""";
	}
}
