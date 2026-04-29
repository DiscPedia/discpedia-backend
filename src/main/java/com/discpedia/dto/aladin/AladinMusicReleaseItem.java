package com.discpedia.dto.aladin;

import com.discpedia.entity.AladinMusicReleaseEntity;
import com.discpedia.entity.AladinMusicReleaseType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import tools.jackson.databind.JsonNode;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AladinMusicReleaseItem(
		String title,
		String link,
		String author,
		String pubDate,
		String description,
		String isbn,
		String isbn13,
		@JsonProperty("itemId") Long itemId,
		Integer priceSales,
		Integer priceStandard,
		String mallType,
		String stockStatus,
		Integer mileage,
		String cover,
		Integer categoryId,
		String categoryName,
		String publisher,
		Integer salesPoint,
		Boolean adult,
		Boolean fixedPrice,
		Integer customerReviewRank,
		String bestDuration,
		Integer bestRank,
		JsonNode subInfo) {

	public String identityValue() {
		if (isbn13 != null && !isbn13.isBlank()) {
			return isbn13;
		}
		if (itemId != null) {
			return itemId.toString();
		}
		return null;
	}

	public AladinMusicReleaseEntity toEntity(String subInfo, boolean latestItem) {
		return AladinMusicReleaseEntity.builder()
				.title(this.title())
				.type(AladinMusicReleaseType.fromTitle(this.title()))
				.link(this.link())
				.author(this.author())
				.pubDate(this.pubDate())
				.description(this.description())
				.isbn(blankToNull(this.isbn()))
				.isbn13(blankToNull(this.isbn13()))
				.itemId(this.itemId())
				.priceSales(this.priceSales())
				.priceStandard(this.priceStandard())
				.mallType(this.mallType())
				.stockStatus(this.stockStatus())
				.mileage(this.mileage())
				.cover(this.cover())
				.categoryId(this.categoryId())
				.categoryName(this.categoryName())
				.publisher(this.publisher())
				.salesPoint(this.salesPoint())
				.adult(this.adult())
				.fixedPrice(this.fixedPrice())
				.customerReviewRank(this.customerReviewRank())
				.bestDuration(this.bestDuration())
				.bestRank(this.bestRank())
				.subInfo(subInfo)
				.latestItem(latestItem)
				.createdAt(Instant.now())
				.build();
	}

	private static String blankToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value;
	}
}
