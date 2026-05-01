package com.discpedia.dto.spotify;

import java.util.List;

public record SpotifyAlbumResponse(
		String id,
		String name,
		String albumType,
		int totalTracks,
		String releaseDate,
		String releaseDatePrecision,
		String spotifyUrl,
		String uri,
		List<SpotifyImageResponse> images,
		List<SpotifyArtistResponse> artists) {
}
