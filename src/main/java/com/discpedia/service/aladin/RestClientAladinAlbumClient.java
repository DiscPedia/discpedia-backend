package com.discpedia.service.aladin;

import com.discpedia.config.AladinProperties;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "aladin")
public class RestClientAladinAlbumClient implements AladinAlbumClient {

	private static final Logger log = LoggerFactory.getLogger(RestClientAladinAlbumClient.class);
	private static final String QUERY_TYPE = "Keyword";
	private static final String SEARCH_TARGET = "Music";
	private static final String ITEM_ID_TYPE = "ItemId";
	private static final String COVER = "Big";
	private static final String OUTPUT = "JS";
	private static final String VERSION = "20131101";

	private final RestClient restClient;
	private final AladinProperties properties;

	RestClientAladinAlbumClient(
			@Qualifier("aladinRestClient") RestClient restClient,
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
	public AladinMusicReleaseResponse searchAlbums(String query, int start, int maxResults, String sort) {
		long startedAt = System.nanoTime();
		try {
			AladinMusicReleaseResponse response = restClient.get()
					.uri(properties.getAlbums().getSearchEndpoint(), uriBuilder -> uriBuilder
							.queryParam("ttbkey", properties.getTtbKey())
							.queryParam("Query", query)
							.queryParam("QueryType", QUERY_TYPE)
							.queryParam("MaxResults", maxResults)
							.queryParam("start", start)
							.queryParam("SearchTarget", SEARCH_TARGET)
							.queryParam("Sort", sort)
							.queryParam("Cover", COVER)
							.queryParam("output", OUTPUT)
							.queryParam("Version", VERSION)
							.build())
					.retrieve()
					.body(AladinMusicReleaseResponse.class);
			log.info("external_api_succeeded service=aladin operation=album_search durationMs={}", durationMs(startedAt));
			return response;
		}
		catch (RuntimeException ex) {
			log.warn(
					"external_api_failed service=aladin operation=album_search durationMs={} error={}",
					durationMs(startedAt),
					ex.getClass().getSimpleName());
			throw ex;
		}
	}

	@Override
	public AladinMusicReleaseResponse fetchAlbumDetail(long aladinItemId) {
		long startedAt = System.nanoTime();
		try {
			AladinMusicReleaseResponse response = restClient.get()
					.uri(properties.getAlbums().getLookupEndpoint(), uriBuilder -> uriBuilder
							.queryParam("ttbkey", properties.getTtbKey())
							.queryParam("ItemId", aladinItemId)
							.queryParam("ItemIdType", ITEM_ID_TYPE)
							.queryParam("Cover", COVER)
							.queryParam("output", OUTPUT)
							.queryParam("Version", VERSION)
							.build())
					.retrieve()
					.body(AladinMusicReleaseResponse.class);
			log.info("external_api_succeeded service=aladin operation=album_detail durationMs={}", durationMs(startedAt));
			return response;
		}
		catch (RuntimeException ex) {
			log.warn(
					"external_api_failed service=aladin operation=album_detail durationMs={} error={}",
					durationMs(startedAt),
					ex.getClass().getSimpleName());
			throw ex;
		}
	}

	private static long durationMs(long startedAt) {
		return (System.nanoTime() - startedAt) / 1_000_000;
	}
}
