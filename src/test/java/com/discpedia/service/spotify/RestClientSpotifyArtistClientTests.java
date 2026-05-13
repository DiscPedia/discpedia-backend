package com.discpedia.service.spotify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.discpedia.dto.spotify.SpotifyArtistSearchResponse;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RestClientSpotifyArtistClientTests {

	@Test
	void searchesArtistsWithClientCredentialsToken() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.spotify.com/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		SpotifyAccessTokenService tokenService = Mockito.mock(SpotifyAccessTokenService.class);
		when(tokenService.accessToken()).thenReturn("access-token");
		RestClientSpotifyArtistClient client = new RestClientSpotifyArtistClient(builder.build(), tokenService);

		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=artist&market=KR&limit=20&offset=0"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
				.andExpect(queryParam("q", "iu"))
				.andExpect(queryParam("type", "artist"))
				.andExpect(queryParam("market", "KR"))
				.andRespond(withSuccess(artistSearchJson(), MediaType.APPLICATION_JSON));

		SpotifyArtistSearchResponse response = client.searchArtists("iu", "KR", 20, 0);

		assertThat(response.limit()).isEqualTo(20);
		assertThat(response.offset()).isZero();
		assertThat(response.total()).isEqualTo(1);
		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).id()).isEqualTo("artist-1");
		assertThat(response.items().get(0).name()).isEqualTo("IU");
		assertThat(response.items().get(0).spotifyUrl()).isEqualTo("https://open.spotify.com/artist/artist-1");
		assertThat(response.items().get(0).href()).isEqualTo("https://api.spotify.com/v1/artists/artist-1");
		assertThat(response.items().get(0).uri()).isEqualTo("spotify:artist:artist-1");
		assertThat(response.items().get(0).images()).hasSize(1);
		assertThat(response.items().get(0).genres()).containsExactly("k-pop");
		assertThat(response.items().get(0).popularity()).isEqualTo(85);
		assertThat(response.items().get(0).followersTotal()).isEqualTo(1234567);
		server.verify();
	}

	@Test
	void clearsTokenAndRetriesOnceWhenUnauthorized() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.spotify.com/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		SpotifyAccessTokenService tokenService = Mockito.mock(SpotifyAccessTokenService.class);
		when(tokenService.accessToken()).thenReturn("expired-token", "new-token");
		RestClientSpotifyArtistClient client = new RestClientSpotifyArtistClient(builder.build(), tokenService);

		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=artist&market=KR&limit=20&offset=0"))
				.andRespond(withStatus(HttpStatus.UNAUTHORIZED));
		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=artist&market=KR&limit=20&offset=0"))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer new-token"))
				.andRespond(withSuccess(artistSearchJson(), MediaType.APPLICATION_JSON));

		SpotifyArtistSearchResponse response = client.searchArtists("iu", "KR", 20, 0);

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
		RestClientSpotifyArtistClient client = new RestClientSpotifyArtistClient(builder.build(), tokenService);

		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=artist&market=KR&limit=20&offset=0"))
				.andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).header("Retry-After", "0"));
		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=artist&market=KR&limit=20&offset=0"))
				.andRespond(withSuccess(artistSearchJson(), MediaType.APPLICATION_JSON));

		SpotifyArtistSearchResponse response = client.searchArtists("iu", "KR", 20, 0);

		assertThat(response.total()).isEqualTo(1);
		server.verify();
	}

	@Test
	void retriesServerErrorWithBackoff() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.spotify.com/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		SpotifyAccessTokenService tokenService = Mockito.mock(SpotifyAccessTokenService.class);
		when(tokenService.accessToken()).thenReturn("access-token");
		RestClientSpotifyArtistClient client = new RestClientSpotifyArtistClient(builder.build(), tokenService);

		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=artist&market=KR&limit=20&offset=0"))
				.andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
		server.expect(requestTo("https://api.spotify.com/v1/search?q=iu&type=artist&market=KR&limit=20&offset=0"))
				.andRespond(withSuccess(artistSearchJson(), MediaType.APPLICATION_JSON));

		SpotifyArtistSearchResponse response = client.searchArtists("iu", "KR", 20, 0);

		assertThat(response.total()).isEqualTo(1);
		server.verify();
	}

	private static String artistSearchJson() {
		return """
				{
					"artists": {
						"href": "https://api.spotify.com/v1/search?query=iu&type=artist&offset=0&limit=20",
						"limit": 20,
						"next": null,
						"offset": 0,
						"previous": null,
						"total": 1,
						"items": [
							{
								"external_urls": {
									"spotify": "https://open.spotify.com/artist/artist-1"
								},
								"followers": {
									"href": null,
									"total": 1234567
								},
								"genres": ["k-pop"],
								"href": "https://api.spotify.com/v1/artists/artist-1",
								"id": "artist-1",
								"images": [
									{
										"url": "https://i.scdn.co/image/artist",
										"height": 640,
										"width": 640
									}
								],
								"name": "IU",
								"popularity": 85,
								"type": "artist",
								"uri": "spotify:artist:artist-1"
							}
						]
					}
				}
				""";
	}
}
