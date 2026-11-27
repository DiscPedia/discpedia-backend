package com.discpedia.service.ai;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import java.time.LocalDate;

public record AiVerifiedAlbum(
		long albumId,
		String title,
		String artistName,
		String coverImageUrl,
		MediaType mediaType,
		Integer salePrice,
		Integer usedPrice,
		LocalDate usedPriceObservedDate,
		String reason) {
}
