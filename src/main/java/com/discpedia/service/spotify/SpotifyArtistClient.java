package com.discpedia.service.spotify;

import com.discpedia.dto.spotify.SpotifyArtistSearchResponse;

public interface SpotifyArtistClient {

	SpotifyArtistSearchResponse searchArtists(String query, String market, int limit, int offset);
}
