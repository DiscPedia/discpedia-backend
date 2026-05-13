package com.discpedia.dto.spotify;

import java.util.List;

public record SpotifyArtistDetailResponse(
		String id,
		String name,
		String spotifyUrl,
		String href,
		String uri,
		List<SpotifyImageResponse> images,
		List<String> genres,
		Integer popularity,
		Integer followersTotal) {
}
