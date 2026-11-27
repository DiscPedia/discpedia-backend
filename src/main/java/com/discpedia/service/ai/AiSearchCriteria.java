package com.discpedia.service.ai;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AiSearchCriteria(
		MediaType mediaType,
		@Positive Integer maxPrice,
		Boolean usedOnly,
		MusicGenre genre,
		Region region,
		@Size(max = 120) String mood) {

	static final AiSearchCriteria EMPTY = new AiSearchCriteria(null, null, null, null, null, null);

	public enum Region {
		DOMESTIC, INTERNATIONAL
	}
}
