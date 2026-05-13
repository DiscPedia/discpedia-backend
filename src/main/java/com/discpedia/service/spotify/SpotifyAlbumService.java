package com.discpedia.service.spotify;

import com.discpedia.config.SpotifyProperties;
import com.discpedia.dto.spotify.SpotifyAlbumResponse;
import com.discpedia.dto.spotify.SpotifyAlbumSearchResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class SpotifyAlbumService {

	private final SpotifyAlbumClient client;
	private final SpotifyProperties properties;

	public SpotifyAlbumSearchResponse searchAlbums(String query, String market, int limit, int offset) {
		validateSearchParameters(limit, offset);
		String resolvedMarket = market == null || market.isBlank() ? properties.getDefaultMarket() : market;
		return client.searchAlbums(query, resolvedMarket, limit, offset);
	}

	public SpotifyAlbumResponse getAlbum(String albumId, String market) {
		String resolvedMarket = market == null || market.isBlank() ? properties.getDefaultMarket() : market;
		return client.getAlbum(albumId, resolvedMarket);
	}

	private static void validateSearchParameters(int limit, int offset) {
		if (limit < 1 || limit > 10) {
			throw new IllegalArgumentException("limit must be between 1 and 10");
		}
		if (offset < 0 || offset > 1000) {
			throw new IllegalArgumentException("offset must be between 0 and 1000");
		}
	}
}
