package com.discpedia.dto.aladin;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AladinUsedMusicResponse(
		Integer totalResults,
		Integer startIndex,
		Integer itemsPerPage,
		List<AladinUsedMusicItem> item) {

	public List<AladinUsedMusicItem> items() {
		if (item == null) {
			return List.of();
		}
		return item;
	}
}
