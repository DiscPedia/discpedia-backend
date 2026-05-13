package com.discpedia.service.spotify;

import com.discpedia.dto.spotify.SpotifyAlbumSearchResponse;
import com.discpedia.dto.spotify.SpotifyAlbumResponse;

public interface SpotifyAlbumClient {

	SpotifyAlbumSearchResponse searchAlbums(String query, String market, int limit, int offset);

	SpotifyAlbumResponse getAlbum(String albumId, String market);
}
