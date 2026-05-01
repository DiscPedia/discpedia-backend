package com.discpedia.service.spotify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.discpedia.config.SpotifyProperties;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class SpotifyAccessTokenServiceTests {

	@Test
	void requestsClientCredentialsTokenAndCachesIt() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		SpotifyAccessTokenService service = new SpotifyAccessTokenService(
				builder.build(),
				properties(),
				Clock.fixed(Instant.parse("2026-05-01T00:00:00Z"), ZoneOffset.UTC));

		server.expect(requestTo("https://accounts.spotify.com/api/token"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header("Authorization", "Basic " + basicAuthValue()))
				.andExpect(content().string("grant_type=client_credentials"))
				.andRespond(withSuccess("""
						{
							"access_token": "spotify-access-token",
							"token_type": "Bearer",
							"expires_in": 3600
						}
						""", MediaType.APPLICATION_JSON));

		assertThat(service.accessToken()).isEqualTo("spotify-access-token");
		assertThat(service.accessToken()).isEqualTo("spotify-access-token");
		server.verify();
	}

	private static SpotifyProperties properties() {
		SpotifyProperties properties = new SpotifyProperties();
		properties.setClientId("client-id");
		properties.setClientSecret("client-secret");
		return properties;
	}

	private static String basicAuthValue() {
		return Base64.getEncoder().encodeToString("client-id:client-secret".getBytes(StandardCharsets.UTF_8));
	}
}
