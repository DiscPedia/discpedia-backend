package com.discpedia.dto.v1;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import io.swagger.v3.oas.annotations.media.Schema;
import tools.jackson.databind.JsonNode;

public final class V1NewReleaseDtos {

	private V1NewReleaseDtos() {
	}

	public record NewReleaseResponse(
			@Schema(example = "1") long newReleaseId,
			@Schema(example = "393132321") Long aladinItemId,
			@Schema(example = "Team Baby LP") String title,
			@Schema(example = "검정치마") String artistName,
			MediaType mediaType,
			@Schema(example = "2026-05-13") String releaseDate,
			@Schema(example = "39000") int priceSales,
			@Schema(example = "55000") int priceStandard,
			@Schema(example = "https://image.aladin.co.kr/product/39313/23/coversum/example.jpg") String coverImageUrl,
			@Schema(example = "https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=393132321") String productUrl,
			@Schema(example = "음반>가요>LP") String categoryName,
			@Schema(example = "알라딘(디폴트)") String publisher) {
	}

	public record NewReleaseDetailResponse(
			@Schema(example = "393132321") Long aladinItemId,
			@Schema(example = "Team Baby LP") String title,
			@Schema(example = "검정치마") String artistName,
			MediaType mediaType,
			@Schema(example = "39000") int priceSales,
			@Schema(example = "55000") int priceStandard,
			@Schema(example = "https://image.aladin.co.kr/product/39313/23/coversum/example.jpg") String coverImageUrl,
			@Schema(example = "https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=393132321") String productUrl,
			@Schema(example = "음반>가요>LP") String categoryName,
			@Schema(example = "알라딘(디폴트)") String publisher,
			@Schema(example = "상세 설명") String description,
			@Schema(example = "2026-05-13") String pubDate,
			@Schema(example = "U123") String isbn,
			@Schema(example = "9790000000001") String isbn13,
			@Schema(example = "MUSIC") String mallType,
			@Schema(example = "") String stockStatus,
			@Schema(example = "0") int mileage,
			@Schema(example = "31") int salesPoint,
			@Schema(example = "false") Boolean adult,
			@Schema(example = "true") Boolean fixedPrice,
			@Schema(example = "0") int customerReviewRank,
			JsonNode subInfo) {
	}
}
