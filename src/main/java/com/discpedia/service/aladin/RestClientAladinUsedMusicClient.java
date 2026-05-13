package com.discpedia.service.aladin;

import com.discpedia.config.AladinProperties;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RestClientAladinUsedMusicClient implements AladinUsedMusicClient {

	private static final String QUERY_TYPE = "ItemNewAll";
	private static final String SEARCH_TARGET = "Used";
	private static final String SUB_SEARCH_TARGET = "Music";
	private static final String ITEM_ID_TYPE = "ItemId";
	private static final String OPT_RESULT = "usedList";
	private static final String OUTPUT = "JS";
	private static final String VERSION = "20131101";

	private final RestClient restClient;
	private final AladinProperties properties;

	RestClientAladinUsedMusicClient(
			@Qualifier("aladinUsedMusicRestClient") RestClient restClient,
			AladinProperties properties) {
		this.restClient = restClient;
		this.properties = properties;
	}

	@PostConstruct
	void validateConfig() {
		if (properties.getTtbKey() == null || properties.getTtbKey().isBlank()) {
			throw new IllegalStateException("ALADIN_TTB_KEY is required");
		}
	}

	@Override
	public AladinUsedMusicResponse fetchLatestUsedMusic(int start, int maxResults) {
		return restClient.get()
				.uri(properties.getUsedMusic().getEndpoint(), uriBuilder -> uriBuilder
						.queryParam("ttbkey", properties.getTtbKey())
						.queryParam("QueryType", QUERY_TYPE)
						.queryParam("MaxResults", maxResults)
						.queryParam("start", start)
						.queryParam("SearchTarget", SEARCH_TARGET)
						.queryParam("SubSearchTarget", SUB_SEARCH_TARGET)
						.queryParam("output", OUTPUT)
						.queryParam("Version", VERSION)
						.build())
				.retrieve()
				.body(AladinUsedMusicResponse.class);
	}

	@Override
	public AladinUsedMusicResponse fetchUsedMusicDetail(long aladinItemId) {
		return restClient.get()
				.uri(properties.getUsedMusic().getLookupEndpoint(), uriBuilder -> uriBuilder
						.queryParam("ttbkey", properties.getTtbKey())
						.queryParam("ItemId", aladinItemId)
						.queryParam("ItemIdType", ITEM_ID_TYPE)
						.queryParam("OptResult", OPT_RESULT)
						.queryParam("output", OUTPUT)
						.queryParam("Version", VERSION)
						.build())
				.retrieve()
				.body(AladinUsedMusicResponse.class);
	}
}
