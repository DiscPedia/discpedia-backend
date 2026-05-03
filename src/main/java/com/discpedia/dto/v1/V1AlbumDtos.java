package com.discpedia.dto.v1;

import com.discpedia.dto.v1.ApiEnums.AlbumStatus;
import com.discpedia.dto.v1.ApiEnums.Genre;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class V1AlbumDtos {

	private V1AlbumDtos() {
	}

	public record AlbumSummaryResponse(
			@Schema(example = "201") long albumId,
			@Schema(example = "정규 4집 개화") String title,
			@Schema(example = "악뮤") String artistName,
			@Schema(example = "2026-04-07") LocalDate releaseDate,
			MediaType mediaType,
			Genre genre,
			AlbumStatus status,
			@Schema(example = "https://cdn.example.com/albums/201.jpg") String coverImageUrl,
			@Schema(example = "24900") int listPrice,
			@Schema(example = "20800") int salePrice,
			@Schema(example = "4.5") double averageRating,
			@Schema(example = "3") int reviewCount) {
	}

	public record AlbumDetailResponse(
			@Schema(example = "201") long albumId,
			@Schema(example = "정규 4집 개화") String title,
			AlbumArtistResponse artist,
			@Schema(example = "2026-04-07") LocalDate releaseDate,
			MediaType mediaType,
			Genre genre,
			@Schema(example = "음반>가요>발라드/R&B") String categoryPath,
			AlbumStatus status,
			@Schema(example = "https://cdn.example.com/albums/201.jpg") String coverImageUrl,
			@Schema(example = "24900") int listPrice,
			@Schema(example = "20800") int salePrice,
			List<String> specifications,
			ReviewSummaryResponse reviewSummary,
			MarketSummaryResponse marketSummary,
			CollectionStateResponse collectionState) {
	}

	public record AlbumArtistResponse(
			@Schema(example = "10") long artistId,
			@Schema(example = "악뮤") String name) {
	}

	public record ReviewSummaryResponse(
			@Schema(example = "4.5") double averageRating,
			@Schema(example = "3") int ratingCount,
			@Schema(example = "{\"5\": 1, \"4\": 1, \"3\": 1, \"2\": 0, \"1\": 0}")
			Map<String, Integer> ratingDistribution) {
	}

	public record MarketSummaryResponse(
			@Schema(example = "20800") int lowestPrice,
			@Schema(example = "2") int listingCount) {
	}

	public record CollectionStateResponse(
			@Schema(example = "false") boolean inCollection,
			@Schema(nullable = true) Long collectionItemId,
			@Schema(example = "false") boolean inWishlist) {
	}

	public record AlbumBriefResponse(
			@Schema(example = "201") long albumId,
			@Schema(example = "정규 4집 개화") String title,
			@Schema(example = "악뮤") String artistName,
			@Schema(example = "https://cdn.example.com/albums/201.jpg") String coverImageUrl) {
	}
}
