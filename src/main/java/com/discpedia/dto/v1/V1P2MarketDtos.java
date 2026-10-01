package com.discpedia.dto.v1;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.P2ApiEnums.MarketPeriod;
import com.discpedia.dto.v1.P2ApiEnums.PriceAlertCondition;
import com.discpedia.dto.v1.P2ApiEnums.PriceAlertRepeatPolicy;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public final class V1P2MarketDtos {

	private V1P2MarketDtos() {
	}

	@Schema(name = "P2MarketAlbum")
	public record MarketAlbumSnapshotResponse(
			@Schema(example = "393132321") long aladinItemId,
			@Schema(example = "Team Baby LP") String title,
			@Schema(example = "검정치마") String artistName,
			String coverImageUrl) {
	}

	@Schema(name = "P2MarketPricePoint")
	public record MarketPricePointResponse(
			LocalDate date,
			@Schema(nullable = true, example = "39000", description = "매물 없으면 null") Integer representativePrice,
			int listingCount) {
	}

	@Schema(name = "P2MarketPriceSummary")
	public record MarketPriceSummaryResponse(
			@Schema(nullable = true) Integer currentPrice,
			@Schema(nullable = true) Integer lowestPrice,
			@Schema(nullable = true) Integer highestPrice,
			@Schema(nullable = true) Integer changeAmount,
			@Schema(nullable = true, example = "-13.33") BigDecimal changeRate,
			@Schema(nullable = true) LocalDate firstSnapshotDate,
			@Schema(nullable = true) LocalDate lastSnapshotDate) {
	}

	@Schema(name = "P2MarketPriceHistory", description = "[2학기 구현 범위: 구현 전] 시세 이력")
	public record MarketPriceHistoryResponse(
			MarketAlbumSnapshotResponse album,
			MarketPeriod period,
			@Schema(example = "KRW") String currency,
			MarketPriceSummaryResponse summary,
			List<MarketPricePointResponse> points) {
	}

	@Schema(name = "P2CreatePriceAlertRequest")
	public record CreatePriceAlertRequest(
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED) PriceAlertCondition condition,
			@Schema(nullable = true, minimum = "1", example = "35000", description = "목표 가격 조건에만 필수") Integer targetPrice,
			@Schema(nullable = true, minimum = "0", exclusiveMinimum = true, maximum = "1000",
					description = "변동률 조건에만 필수") BigDecimal changeRateThreshold,
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED) PriceAlertRepeatPolicy repeatPolicy,
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "true") Boolean active) {
	}

	@Schema(name = "P2UpdatePriceAlertRequest", description = "보낸 필드만 변경 예정")
	public record UpdatePriceAlertRequest(
			PriceAlertCondition condition,
			@Schema(nullable = true, minimum = "1", example = "35000") Integer targetPrice,
			@Schema(nullable = true, minimum = "0", exclusiveMinimum = true, maximum = "1000") BigDecimal changeRateThreshold,
			PriceAlertRepeatPolicy repeatPolicy,
			Boolean active) {
	}

	@Schema(name = "P2PriceAlert")
	public record PriceAlertResponse(
			@Schema(example = "81") long priceAlertId,
			MarketAlbumSnapshotResponse album,
			PriceAlertCondition condition,
			@Schema(nullable = true) Integer targetPrice,
			@Schema(nullable = true) BigDecimal changeRateThreshold,
			PriceAlertRepeatPolicy repeatPolicy,
			boolean active,
			@Schema(nullable = true) OffsetDateTime lastTriggeredAt,
			OffsetDateTime createdAt,
			OffsetDateTime updatedAt) {
	}

	@Schema(name = "P2MarketMoverAlbum")
	public record MarketMoverAlbumResponse(
			long aladinItemId,
			String title,
			String artistName,
			MediaType mediaType,
			MusicGenre genre,
			String coverImageUrl) {
	}

	@Schema(name = "P2MarketMover")
	public record MarketMoverResponse(
			MarketMoverAlbumResponse album,
			int startPrice,
			int currentPrice,
			int changeAmount,
			@Schema(example = "28.57") BigDecimal changeRate,
			LocalDate firstSnapshotDate,
			LocalDate lastSnapshotDate) {
	}
}
