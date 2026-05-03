package com.discpedia.dto.v1;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public final class V1MarketDtos {

	private V1MarketDtos() {
	}

	public record MarketAlbumResponse(
			@Schema(example = "301") long albumId,
			@Schema(example = "EP 3집 자몽살구클럽") String title,
			@Schema(example = "한로로") String artistName,
			MediaType mediaType,
			@Schema(example = "https://cdn.example.com/albums/301.jpg") String coverImageUrl,
			@Schema(example = "19000") int lowestPrice,
			@Schema(example = "6") int listingCount) {
	}

	public record MarketAlbumSummaryResponse(
			@Schema(example = "301") long albumId,
			@Schema(example = "19000") int lowestPrice,
			@Schema(example = "6") int listingCount,
			@Schema(example = "23000") int recentAveragePrice,
			@Schema(example = "2026-05-03T12:00:00") LocalDateTime updatedAt) {
	}
}
