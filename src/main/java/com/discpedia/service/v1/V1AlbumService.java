package com.discpedia.service.v1;

import com.discpedia.dto.spotify.SpotifyAlbumResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumDetailResponse;
import com.discpedia.exception.SpotifyApiException;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.service.spotify.SpotifyAlbumService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1AlbumService {

	private final SpotifyAlbumService spotifyAlbumService;
	private final ReviewRepository reviewRepository;

	@Transactional(readOnly = true)
	public AlbumDetailResponse album(Long userId, String spotifyAlbumId) {
		SpotifyAlbumResponse album = spotifyAlbum(spotifyAlbumId);
		var reviews = reviewRepository.findBySpotifyAlbumId(spotifyAlbumId);
		return new AlbumDetailResponse(
				album.id(),
				album.name(),
				album.albumType(),
				album.totalTracks(),
				album.releaseDate(),
				album.releaseDatePrecision(),
				album.spotifyUrl(),
				album.uri(),
				album.images(),
				album.artists(),
				V1AlbumMapper.reviewSummary(reviews));
	}

	private SpotifyAlbumResponse spotifyAlbum(String spotifyAlbumId) {
		try {
			return spotifyAlbumService.getAlbum(spotifyAlbumId, null);
		} catch (SpotifyApiException ex) {
			if (ex.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
				throw new V1ApiException(HttpStatus.NOT_FOUND, "ALBUM_NOT_FOUND", "Album not found");
			}
			throw ex;
		}
	}
}
