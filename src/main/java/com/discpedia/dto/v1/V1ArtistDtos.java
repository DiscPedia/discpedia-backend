package com.discpedia.dto.v1;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public final class V1ArtistDtos {

	private V1ArtistDtos() {
	}

	public record ArtistSearchItemResponse(
			@Schema(example = "1") long artistId,
			@Schema(example = "잔나비") String name,
			@Schema(example = "잔나비") String displayName,
			@Schema(example = "Z") String initial,
			@Schema(example = "true") boolean selected) {
	}

	public record FavoriteArtistResponse(
			@Schema(example = "1") long artistId,
			@Schema(example = "잔나비") String name,
			@Schema(example = "Z") String initial) {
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
