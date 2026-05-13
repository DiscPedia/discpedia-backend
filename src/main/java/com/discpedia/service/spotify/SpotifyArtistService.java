package com.discpedia.service.spotify;

import com.discpedia.config.SpotifyProperties;
import com.discpedia.dto.spotify.SpotifyArtistSearchResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class SpotifyArtistService {

	private final SpotifyArtistClient client;
	private final SpotifyProperties properties;

	public SpotifyArtistSearchResponse searchArtists(String query, String market, int limit, int offset) {
		validateSearchParameters(limit, offset);
		String resolvedMarket = market == null || market.isBlank() ? properties.getDefaultMarket() : market;
		return client.searchArtists(query, resolvedMarket, limit, offset);
	}

	private static void validateSearchParameters(int limit, int offset) {
		if (limit < 1 || limit > 50) {
			throw new IllegalArgumentException("limit must be between 1 and 50");
		}
		if (offset < 0 || offset > 1000) {
			throw new IllegalArgumentException("offset must be between 0 and 1000");
		}
	}
}
