package com.discpedia.dto.spotify;

import java.util.List;

public record SpotifyAlbumSearchResponse(
		int limit,
		int offset,
		int total,
		String next,
		String previous,
		List<SpotifyAlbumResponse> items) {
}
