package com.discpedia.dto.spotify;

import java.util.List;

public record SpotifyArtistSearchResponse(
		int limit,
		int offset,
		int total,
		String next,
		String previous,
		List<SpotifyArtistDetailResponse> items) {
}
