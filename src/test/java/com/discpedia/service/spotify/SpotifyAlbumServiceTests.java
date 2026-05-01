package com.discpedia.service.spotify;

import static org.mockito.Mockito.verify;

import com.discpedia.config.SpotifyProperties;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SpotifyAlbumServiceTests {

	@Test
	void usesDefaultMarketWhenRequestMarketIsMissing() {
		SpotifyAlbumClient client = Mockito.mock(SpotifyAlbumClient.class);
		SpotifyProperties properties = new SpotifyProperties();
		properties.setDefaultMarket("KR");
		SpotifyAlbumService service = new SpotifyAlbumService(client, properties);

		service.searchAlbums("iu", null, 20, 0);

		verify(client).searchAlbums("iu", "KR", 20, 0);
	}

	@Test
	void usesRequestMarketWhenPresent() {
		SpotifyAlbumClient client = Mockito.mock(SpotifyAlbumClient.class);
		SpotifyProperties properties = new SpotifyProperties();
		properties.setDefaultMarket("KR");
		SpotifyAlbumService service = new SpotifyAlbumService(client, properties);

		service.searchAlbums("iu", "US", 10, 5);

		verify(client).searchAlbums("iu", "US", 10, 5);
	}
}
