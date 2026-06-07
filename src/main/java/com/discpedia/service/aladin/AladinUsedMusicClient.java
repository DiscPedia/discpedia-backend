package com.discpedia.service.aladin;

import com.discpedia.dto.aladin.AladinUsedMusicResponse;

public interface AladinUsedMusicClient {

	default AladinUsedMusicResponse fetchLatestUsedMusic(int start, int maxResults) {
		return fetchLatestUsedMusic(start, maxResults, null);
	}

	AladinUsedMusicResponse fetchLatestUsedMusic(int start, int maxResults, Integer categoryId);

	AladinUsedMusicResponse fetchUsedMusicDetail(long aladinItemId);
}
