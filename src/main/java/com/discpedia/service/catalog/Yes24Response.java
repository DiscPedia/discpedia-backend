package com.discpedia.service.catalog;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

@JsonIgnoreProperties(ignoreUnknown = true)
record Yes24Response(boolean success, String errorCode, Data data) {

	@JsonIgnoreProperties(ignoreUnknown = true)
	record Data(Integer totalCount, List<Item> items) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record Item(
			Long itemId,
			String title,
			String author,
			String goodsType,
			String goodsSortNm,
			String publishDate,
			String cover,
			String publisher,
			BigDecimal salePrice,
			BigDecimal shopPrice,
			String isbn10,
			String isbn13,
			String itemStatus,
			Integer yesPoint,
			Integer salePoint,
			String adultYn,
			ContentDetail contentDetail) {

		boolean isMusic() {
			return mediaType() != MediaType.ETC || "음악관련".equals(goodsType)
					|| (goodsSortNm != null && (goodsSortNm.startsWith("CD/LP") || goodsSortNm.startsWith("음반")));
		}

		CatalogAlbum toAlbum() {
			var id = CatalogAlbumId.fromYes24(itemId);
			var productUrl = "https://www.yes24.com/product/goods/" + itemId;
			return new CatalogAlbum(id, title, author, mediaType(), releaseDate(publishDate), cover, productUrl,
					publisher, null, goodsSortNm, won(salePrice), won(shopPrice), description(), isbn10, isbn13,
					"MUSIC", itemStatus,
					yesPoint == null ? 0 : yesPoint, salePoint == null ? 0 : salePoint, adult(), null, 0, null);
		}

		private MediaType mediaType() {
			String type = goodsType == null ? "" : goodsType.strip().toUpperCase(Locale.ROOT);
			return switch (type) {
				case "CD" -> MediaType.CD;
				case "LP", "VINYL" -> MediaType.LP;
				default -> MediaType.ETC;
			};
		}

		private String description() {
			return contentDetail == null ? null : contentDetail.bookIntroduction();
		}

		private Boolean adult() {
			if ("Y".equals(adultYn)) {
				return true;
			}
			return "N".equals(adultYn) ? Boolean.FALSE : null;
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record ContentDetail(String bookIntroduction) {
	}

	private static String releaseDate(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			var format = value.length() == 8 ? DateTimeFormatter.BASIC_ISO_DATE : DateTimeFormatter.ISO_LOCAL_DATE;
			return LocalDate.parse(value, format).toString();
		}
		catch (DateTimeParseException ex) {
			return null;
		}
	}

	private static int won(BigDecimal value) {
		if (value == null || value.signum() < 0) {
			return 0;
		}
		try {
			return value.intValueExact();
		}
		catch (ArithmeticException ex) {
			return 0;
		}
	}
}
