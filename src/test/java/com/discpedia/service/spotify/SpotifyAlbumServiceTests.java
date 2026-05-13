package com.discpedia.service.spotify;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

		service.searchAlbums("iu", null, 5, 0);

		verify(client).searchAlbums("iu", "KR", 5, 0);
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

	@Test
	void getsAlbumWithDefaultMarketWhenRequestMarketIsMissing() {
		SpotifyAlbumClient client = Mockito.mock(SpotifyAlbumClient.class);
		SpotifyProperties properties = new SpotifyProperties();
		properties.setDefaultMarket("KR");
		SpotifyAlbumService service = new SpotifyAlbumService(client, properties);

		service.getAlbum("album-1", null);

		verify(client).getAlbum("album-1", "KR");
	}

	@Test
	void rejectsInvalidLimitBeforeCallingSpotify() {
		SpotifyAlbumClient client = Mockito.mock(SpotifyAlbumClient.class);
		SpotifyAlbumService service = new SpotifyAlbumService(client, new SpotifyProperties());

		assertThatThrownBy(() -> service.searchAlbums("iu", null, 11, 0))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("limit must be between 1 and 10");
	}

	@Test
	void rejectsInvalidOffsetBeforeCallingSpotify() {
		SpotifyAlbumClient client = Mockito.mock(SpotifyAlbumClient.class);
		SpotifyAlbumService service = new SpotifyAlbumService(client, new SpotifyProperties());

		assertThatThrownBy(() -> service.searchAlbums("iu", null, 5, 1001))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("offset must be between 0 and 1000");
	}
}
