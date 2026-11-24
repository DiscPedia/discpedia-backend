package com.discpedia.service.aladin;

import com.discpedia.config.AladinProperties;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "aladin")
public class RestClientAladinUsedMusicClient implements AladinUsedMusicClient {

	private static final Logger log = LoggerFactory.getLogger(RestClientAladinUsedMusicClient.class);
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
	public AladinUsedMusicResponse fetchLatestUsedMusic(int start, int maxResults, Integer categoryId) {
		long startedAt = System.nanoTime();
		try {
			AladinUsedMusicResponse response = restClient.get()
					.uri(properties.getUsedMusic().getEndpoint(), uriBuilder -> {
						uriBuilder
								.queryParam("ttbkey", properties.getTtbKey())
								.queryParam("QueryType", QUERY_TYPE)
								.queryParam("MaxResults", maxResults)
								.queryParam("start", start)
								.queryParam("SearchTarget", SEARCH_TARGET)
								.queryParam("SubSearchTarget", SUB_SEARCH_TARGET);
						if (categoryId != null) {
							uriBuilder.queryParam("CategoryId", categoryId);
						}
						return uriBuilder
								.queryParam("output", OUTPUT)
								.queryParam("Version", VERSION)
								.build();
					})
					.retrieve()
					.body(AladinUsedMusicResponse.class);
			log.info("external_api_succeeded service=aladin operation=used_music_latest durationMs={}", durationMs(startedAt));
			return response;
		}
		catch (RuntimeException ex) {
			log.warn(
					"external_api_failed service=aladin operation=used_music_latest durationMs={} error={}",
					durationMs(startedAt),
					ex.getClass().getSimpleName());
			throw ex;
		}
	}

	@Override
	public AladinUsedMusicResponse fetchUsedMusicDetail(long aladinItemId) {
		long startedAt = System.nanoTime();
		try {
			AladinUsedMusicResponse response = restClient.get()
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
			log.info("external_api_succeeded service=aladin operation=used_music_detail durationMs={}", durationMs(startedAt));
			return response;
		}
		catch (RuntimeException ex) {
			log.warn(
					"external_api_failed service=aladin operation=used_music_detail durationMs={} error={}",
					durationMs(startedAt),
					ex.getClass().getSimpleName());
			throw ex;
		}
	}

	private static long durationMs(long startedAt) {
		return (System.nanoTime() - startedAt) / 1_000_000;
	}
}
