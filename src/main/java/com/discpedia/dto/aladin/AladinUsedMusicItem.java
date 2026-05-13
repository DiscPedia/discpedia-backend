package com.discpedia.dto.aladin;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AladinUsedMusicItem(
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
		Integer customerReviewRank,
		JsonNode subInfo) {

	public String usedType() {
		if (subInfo == null || subInfo.isNull() || subInfo.get("usedType") == null) {
			return null;
		}
		return subInfo.get("usedType").asText();
	}
}
