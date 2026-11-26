package com.discpedia.dto.v1;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;

public final class V1AlbumDtos {

	private V1AlbumDtos() {
	}

	public record AlbumSearchResponse(
			@Schema(example = "10") int limit,
			@Schema(example = "0") int offset,
			@Schema(example = "42") int total,
			List<AlbumResponse> items) {
	}

	public record AlbumResponse(
			@Schema(example = "393132321") Long aladinItemId,
			@Schema(example = "Team Baby LP") String title,
			@Schema(example = "검정치마") String artistName,
			MediaType mediaType,
			@Schema(example = "2026-05-13") String releaseDate,
			@Schema(example = "https://image.aladin.co.kr/product/39313/23/coversum/example.jpg") String coverImageUrl,
			@Schema(example = "https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=393132321") String productUrl,
			@Schema(example = "알라딘(디폴트)") String publisher,
			@Schema(example = "음반>가요>LP") String categoryName,
			@Schema(example = "39000") int priceSales,
			@Schema(example = "55000") int priceStandard) {
	}

	public record AlbumDetailResponse(
			@Schema(example = "393132321") Long aladinItemId,
			@Schema(example = "Team Baby LP") String title,
			@Schema(example = "검정치마") String artistName,
			MediaType mediaType,
			@Schema(example = "2026-05-13") String releaseDate,
			@Schema(example = "https://image.aladin.co.kr/product/39313/23/coversum/example.jpg") String coverImageUrl,
			@Schema(example = "https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=393132321") String productUrl,
			@Schema(example = "알라딘(디폴트)") String publisher,
			@Schema(example = "음반>가요>LP") String categoryName,
			@Schema(example = "39000") int priceSales,
			@Schema(example = "55000") int priceStandard,
			@Schema(example = "상품 설명") String description,
			@Schema(example = "U123") String isbn,
			@Schema(example = "9790000000001") String isbn13,
			@Schema(example = "MUSIC") String mallType,
			@Schema(example = "") String stockStatus,
			@Schema(example = "0") int mileage,
			@Schema(example = "31") int salesPoint,
			@Schema(example = "false") Boolean adult,
			@Schema(example = "true") Boolean fixedPrice,
			@Schema(example = "0") int customerReviewRank,
			JsonNode subInfo,
			AlbumUsedInfoResponse used,
			ReviewSummaryResponse reviewSummary) {
	}

	public record AlbumUsedInfoResponse(
			@Schema(example = "39000") int usedPrice,
			@Schema(example = "55000") int originalPrice,
			@Schema(example = "userUsed") String usedType,
			JsonNode subInfo,
			@Schema(nullable = true, description = "저장 관측의 중고 매물 수") Integer listingCount,
			@Schema(nullable = true, description = "한국시간 기준 시세 관측일") LocalDate observedDate) {
	}

	public record ReviewSummaryResponse(
			@Schema(example = "4.5") double averageRating,
			@Schema(example = "3") int ratingCount,
			@Schema(example = "{\"5\": 1, \"4\": 1, \"3\": 1, \"2\": 0, \"1\": 0}")
			Map<String, Integer> ratingDistribution) {
	}

	public record AlbumBriefResponse(
			@Schema(example = "393132321") Long albumId,
			@Schema(example = "Team Baby LP") String title,
			@Schema(example = "검정치마") String artistName,
			@Schema(example = "https://image.aladin.co.kr/product/39313/23/coversum/example.jpg") String coverImageUrl) {
	}
}
