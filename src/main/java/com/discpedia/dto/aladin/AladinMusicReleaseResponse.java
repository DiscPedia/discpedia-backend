package com.discpedia.dto.aladin;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AladinMusicReleaseResponse(List<AladinMusicReleaseItem> item) {

	public List<AladinMusicReleaseItem> items() {
		if (item == null) {
			return List.of();
		}
		return item;
	}
}
