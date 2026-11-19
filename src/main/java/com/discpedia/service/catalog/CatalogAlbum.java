package com.discpedia.service.catalog;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import tools.jackson.databind.JsonNode;

public record CatalogAlbum(
		long id,
		String title,
		String artist,
		MediaType mediaType,
		String releaseDate,
		String coverUrl,
		String productUrl,
		String publisher,
		Integer categoryId,
		String categoryName,
		int salePrice,
		int listPrice,
		String description,
		String isbn,
		String isbn13,
		String mallType,
		String stockStatus,
		int mileage,
		int salesPoint,
		Boolean adult,
		Boolean fixedPrice,
		int customerReviewRank,
		JsonNode extraInfo) {

	public CatalogAlbum {
		title = title == null ? "" : title;
		artist = artist == null ? "" : artist;
	}
}
