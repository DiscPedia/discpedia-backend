package com.discpedia.dto.v1;

import com.discpedia.dto.spotify.SpotifyArtistResponse;
import com.discpedia.dto.spotify.SpotifyImageResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;

public final class V1AlbumDtos {

	private V1AlbumDtos() {
	}

	public record AlbumDetailResponse(
			@Schema(example = "4m2880jivSbbyEGAKfITCa") String albumId,
			@Schema(example = "OK Computer") String name,
			@Schema(example = "album") String albumType,
			@Schema(example = "12") int totalTracks,
			@Schema(example = "1997-05-28") String releaseDate,
			@Schema(example = "day") String releaseDatePrecision,
			@Schema(example = "https://open.spotify.com/album/4m2880jivSbbyEGAKfITCa") String spotifyUrl,
			@Schema(example = "spotify:album:4m2880jivSbbyEGAKfITCa") String uri,
			List<SpotifyImageResponse> images,
			List<SpotifyArtistResponse> artists,
			ReviewSummaryResponse reviewSummary) {
	}

	public record ReviewSummaryResponse(
			@Schema(example = "4.5") double averageRating,
			@Schema(example = "3") int ratingCount,
			@Schema(example = "{\"5\": 1, \"4\": 1, \"3\": 1, \"2\": 0, \"1\": 0}")
			Map<String, Integer> ratingDistribution) {
	}

	public record AlbumBriefResponse(
			@Schema(example = "4m2880jivSbbyEGAKfITCa") String albumId,
			@Schema(example = "OK Computer") String title,
			@Schema(example = "Radiohead") String artistName,
			@Schema(example = "https://i.scdn.co/image/cover") String coverImageUrl) {
	}
}
