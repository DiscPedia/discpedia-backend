package com.discpedia.service.aladin;

import com.discpedia.config.AladinProperties;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@RequiredArgsConstructor
@Component
public class RestClientAladinMusicReleaseClient implements AladinMusicReleaseClient {

	private static final String QUERY_TYPE = "ItemNewAll";
	private static final String SEARCH_TARGET = "Music";
	private static final String OUTPUT = "JS";
	private static final String VERSION = "20131101";

	private final RestClient restClient;
	private final AladinProperties properties;

	@PostConstruct
	void validateConfig() {
		if (properties.getTtbKey() == null || properties.getTtbKey().isBlank()) {
			throw new IllegalStateException("ALADIN_TTB_KEY is required");
		}
	}

	@Override
	public AladinMusicReleaseResponse fetchMusicNewReleases(int start, int maxResults) {
		return restClient.get()
				.uri(properties.getMusicNewReleases().getEndpoint(), uriBuilder -> uriBuilder
						.queryParam("ttbkey", properties.getTtbKey())
						.queryParam("QueryType", QUERY_TYPE)
						.queryParam("MaxResults", maxResults)
						.queryParam("start", start)
						.queryParam("SearchTarget", SEARCH_TARGET)
						.queryParam("output", OUTPUT)
						.queryParam("Version", VERSION)
						.build())
				.retrieve()
				.body(AladinMusicReleaseResponse.class);
	}
}
