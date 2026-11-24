package com.discpedia.dto.v1;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class V1CollectionDtos {

	private V1CollectionDtos() {
	}

	public record CollectionSummaryResponse(
			@Schema(example = "1274000", description = "OWNED 항목의 최신 평가 금액 합계(KRW)") long totalValue,
			CollectionCountsResponse counts) {
	}

	public record CollectionCountsResponse(
			@Schema(example = "25") int total,
			@Schema(example = "18") int lp,
			@Schema(example = "7") int cd,
			@Schema(example = "5") int wishlist,
			@Schema(example = "18") int etc) {
	}

	public record CollectionAlbumResponse(
			@Schema(example = "111222333") long aladinItemId,
			@Schema(example = "리스트 : 피아노 협주곡 1번 / 라벨 : 피아노 협주곡") String title,
			@Schema(example = "리스트") String artistName,
			@Schema(example = "2026-03-31") String releaseDate,
			MediaType mediaType,
			@Schema(example = "https://cdn.example.com/albums/201.jpg") String coverImageUrl) {
	}

	public record CollectionItemResponse(
			@Schema(example = "1001") long collectionItemId,
			CollectionAlbumResponse album,
			CollectionStatus status,
			AlbumCondition condition,
			@Schema(example = "45000") int purchasePrice,
			@Schema(example = "55000") int currentEstimatedPrice,
			@Schema(nullable = true, example = "22.0") BigDecimal priceChangeRate,
			@Schema(nullable = true, example = "10000") Integer priceChangeAmount) {
	}

	public record CreateCollectionRequest(
			@NotNull @Schema(example = "111222333") Long aladinItemId,
			@NotNull CollectionStatus status,
			@NotNull AlbumCondition condition,
			@NotNull @Min(0) @Schema(example = "45000") Integer purchasePrice,
			@Schema(example = "2026-04-05") LocalDate purchaseDate,
			@Schema(example = "알라딘") String purchasePlace,
			@Schema(example = "너무너무 좋았다") String memo) {
	}

	public record CollectionCreatedResponse(
			@Schema(example = "1001") long collectionItemId) {
	}

	public record CollectionItemDetailResponse(
			@Schema(example = "1001") long collectionItemId,
			CollectionAlbumDetailResponse album,
			CollectionStatus status,
			AlbumCondition condition,
			@Schema(example = "45000") int purchasePrice,
			@Schema(example = "2026-04-05") LocalDate purchaseDate,
			@Schema(example = "알라딘") String purchasePlace,
			@Schema(example = "너무너무 좋았다") String memo,
			CollectionMarketValueResponse marketValue) {
	}

	public record CollectionAlbumDetailResponse(
			@Schema(example = "111222333") long aladinItemId,
			@Schema(example = "리스트 : 피아노 협주곡 1번 / 라벨 : 피아노 협주곡") String title,
			@Schema(example = "리스트") String artistName,
			@Schema(example = "2026-03-31") String releaseDate,
			MediaType mediaType,
			@Schema(example = "음반>클래식>협주곡") String categoryPath,
			@Schema(example = "https://cdn.example.com/albums/201.jpg") String coverImageUrl,
			@Schema(example = "25600") int listPrice) {
	}

	public record CollectionMarketValueResponse(
			@Schema(example = "55000") int currentEstimatedPrice,
			@Schema(nullable = true, example = "22.0") BigDecimal priceChangeRate,
			@Schema(nullable = true, example = "10000") Integer priceChangeAmount) {
	}
}
