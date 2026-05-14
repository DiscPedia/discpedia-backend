package com.discpedia.service.aladin;

import com.discpedia.dto.aladin.AladinMusicReleaseResponse;

public interface AladinAlbumClient {

	AladinMusicReleaseResponse searchAlbums(String query, int start, int maxResults, String sort);

	AladinMusicReleaseResponse fetchAlbumDetail(long aladinItemId);
}
