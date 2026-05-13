package com.discpedia.service.spotify;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

import com.discpedia.config.SpotifyProperties;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SpotifyArtistServiceTests {

	@Test
	void usesDefaultMarketWhenRequestMarketIsMissing() {
		SpotifyArtistClient client = Mockito.mock(SpotifyArtistClient.class);
		SpotifyProperties properties = new SpotifyProperties();
		properties.setDefaultMarket("KR");
		SpotifyArtistService service = new SpotifyArtistService(client, properties);

		service.searchArtists("iu", null, 20, 0);

		verify(client).searchArtists("iu", "KR", 20, 0);
	}

	@Test
	void usesRequestMarketWhenPresent() {
		SpotifyArtistClient client = Mockito.mock(SpotifyArtistClient.class);
		SpotifyProperties properties = new SpotifyProperties();
		properties.setDefaultMarket("KR");
		SpotifyArtistService service = new SpotifyArtistService(client, properties);

		service.searchArtists("iu", "US", 50, 5);

		verify(client).searchArtists("iu", "US", 50, 5);
	}

	@Test
	void rejectsInvalidLimitBeforeCallingSpotify() {
		SpotifyArtistClient client = Mockito.mock(SpotifyArtistClient.class);
		SpotifyArtistService service = new SpotifyArtistService(client, new SpotifyProperties());

		assertThatThrownBy(() -> service.searchArtists("iu", null, 51, 0))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("limit must be between 1 and 50");
	}

	@Test
	void rejectsInvalidOffsetBeforeCallingSpotify() {
		SpotifyArtistClient client = Mockito.mock(SpotifyArtistClient.class);
		SpotifyArtistService service = new SpotifyArtistService(client, new SpotifyProperties());

		assertThatThrownBy(() -> service.searchArtists("iu", null, 20, 1001))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("offset must be between 0 and 1000");
	}
}
