package com.discpedia.dto.v1;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public final class V1ArtistDtos {

	private V1ArtistDtos() {
	}

	public record FavoriteArtistResponse(
			@Schema(example = "1") long artistId,
			@Schema(example = "잔나비") String name,
			@Schema(example = "Z") String initial) {
	}

	public record ArtistSearchResponse(
			@Schema(example = "20") int limit,
			@Schema(example = "0") int offset,
			@Schema(example = "1") long total,
			List<FavoriteArtistResponse> items) {
	}

	public record UpdateFavoriteArtistsRequest(
			@NotNull @Schema(example = "[1, 4]") List<Long> artistIds,
			@Schema(example = "true") boolean completeOnboarding) {
	}

	public record UpdateFavoriteArtistsResponse(
			List<FavoriteArtistResponse> favoriteArtists,
			@Schema(example = "true") boolean onboardingCompleted) {
	}
}
