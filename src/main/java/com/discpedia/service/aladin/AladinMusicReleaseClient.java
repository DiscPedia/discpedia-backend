package com.discpedia.service.aladin;

import com.discpedia.dto.aladin.AladinMusicReleaseResponse;

public interface AladinMusicReleaseClient {

	AladinMusicReleaseResponse fetchMusicNewReleases(int start, int maxResults);

	AladinMusicReleaseResponse fetchMusicReleaseDetail(long aladinItemId);
}
