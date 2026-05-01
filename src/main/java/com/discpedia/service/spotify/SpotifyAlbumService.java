package com.discpedia.service.spotify;

import com.discpedia.config.SpotifyProperties;
import com.discpedia.dto.spotify.SpotifyAlbumSearchResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class SpotifyAlbumService {

	private final SpotifyAlbumClient client;
	private final SpotifyProperties properties;

	public SpotifyAlbumSearchResponse searchAlbums(String query, String market, int limit, int offset) {
		String resolvedMarket = market == null || market.isBlank() ? properties.getDefaultMarket() : market;
		return client.searchAlbums(query, resolvedMarket, limit, offset);
	}
}
