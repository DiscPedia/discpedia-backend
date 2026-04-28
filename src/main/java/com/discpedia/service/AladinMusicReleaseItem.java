package com.discpedia.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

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
}
