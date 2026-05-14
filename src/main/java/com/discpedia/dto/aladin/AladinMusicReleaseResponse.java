package com.discpedia.dto.aladin;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AladinMusicReleaseResponse(
		Integer totalResults,
		Integer startIndex,
		Integer itemsPerPage,
		String query,
		List<AladinMusicReleaseItem> item) {

	public AladinMusicReleaseResponse(List<AladinMusicReleaseItem> item) {
		this(null, null, null, null, item);
	}

	public List<AladinMusicReleaseItem> items() {
		if (item == null) {
			return List.of();
		}
		return item;
	}
}
