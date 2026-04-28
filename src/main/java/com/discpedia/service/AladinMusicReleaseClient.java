package com.discpedia.service;

public interface AladinMusicReleaseClient {

	AladinMusicReleaseResponse fetchMusicNewReleases(int start, int maxResults);
}
