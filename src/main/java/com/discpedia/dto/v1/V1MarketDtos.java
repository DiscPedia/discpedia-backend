package com.discpedia.dto.v1;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public final class V1MarketDtos {

	private V1MarketDtos() {
	}

	public record MarketAlbumResponse(
			@Schema(example = "393132321") Long aladinItemId,
			@Schema(example = "[수입][LP] Kaori Momoi - Kaori Momoi Live [Gatefold] [2LP]") String title,
			@Schema(example = "래리 칼튼 (Larry Carlton)") String artistName,
			MediaType mediaType,
			@Schema(example = "10000") int usedPrice,
			@Schema(example = "70900") int originalPrice,
			@Schema(example = "https://image.aladin.co.kr/product/39313/23/coversum/scm123780796463.jpg") String coverImageUrl,
			@Schema(example = "https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=393132321") String productUrl,
			@Schema(example = "userUsed") String usedType,
			@Schema(example = "중고샵>음반>LP>팝") String categoryName,
			@Schema(example = "알라딘(디폴트)") String publisher) {
	}

	public record MarketAlbumSummaryResponse(
			@Schema(example = "301") long albumId,
			@Schema(example = "19000") int lowestPrice,
			@Schema(example = "6") int listingCount,
			@Schema(example = "23000") int recentAveragePrice,
			@Schema(example = "2026-05-03T12:00:00") LocalDateTime updatedAt) {
	}
}
