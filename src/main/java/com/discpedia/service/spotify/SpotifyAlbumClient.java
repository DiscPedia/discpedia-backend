package com.discpedia.service.spotify;

import com.discpedia.dto.spotify.SpotifyAlbumSearchResponse;

public interface SpotifyAlbumClient {

	SpotifyAlbumSearchResponse searchAlbums(String query, String market, int limit, int offset);
}
