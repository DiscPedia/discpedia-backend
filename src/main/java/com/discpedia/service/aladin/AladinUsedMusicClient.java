package com.discpedia.service.aladin;

import com.discpedia.dto.aladin.AladinUsedMusicResponse;

public interface AladinUsedMusicClient {

	AladinUsedMusicResponse fetchLatestUsedMusic(int start, int maxResults);

	AladinUsedMusicResponse fetchUsedMusicDetail(long aladinItemId);
}
