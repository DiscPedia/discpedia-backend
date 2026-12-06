package com.discpedia.service.kopis;

import com.discpedia.config.KopisProperties;
import com.discpedia.exception.V1ApiException;
import java.net.URI;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

@Component
public class KopisClient {

	private static final int MAX_RESPONSE_BYTES = 2 * 1024 * 1024;

	private final RestClient client;
	private final KopisProperties properties;

	KopisClient(@Qualifier("kopisRestClient") RestClient client, KopisProperties properties) {
		this.client = client;
		this.properties = properties;
	}

	public List<Performance> search(String keyword, LocalDate start, LocalDate end, int page, int size) {
		return request(builder -> {
			builder.path("/pblprfr")
					.queryParam("service", properties.getApiKey().strip())
					.queryParam("stdate", start.format(DateTimeFormatter.BASIC_ISO_DATE))
					.queryParam("eddate", end.format(DateTimeFormatter.BASIC_ISO_DATE))
					.queryParam("cpage", page)
					.queryParam("rows", size)
					.queryParam("shcate", "CCCD");
			if (keyword != null && !keyword.isBlank()) {
				builder.queryParam("shprfnm", "{keyword}");
				return builder.build(keyword);
			}
			return builder.build();
		}, KopisResponse::parse, false);
	}

	public PerformanceDetail detail(String kopisId) {
		PerformanceDetail detail = request(builder -> builder.path("/pblprfr/{kopisId}")
						.queryParam("service", properties.getApiKey().strip()).build(kopisId),
				xml -> KopisResponse.parseDetail(xml, kopisId), true);
		if (detail == null) {
			throw new V1ApiException(HttpStatus.NOT_FOUND, "PERFORMANCE_NOT_FOUND", "Performance not found");
		}
		return detail;
	}

	private <T> T request(Function<UriBuilder, URI> uri, Function<byte[], T> parser, boolean allowNotFound) {
		if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
			throw new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "KOPIS_NOT_CONFIGURED", "KOPIS API key is not configured");
		}
		try {
			return client.get().uri(uri).accept(MediaType.APPLICATION_XML).exchange((request, response) -> {
				if (allowNotFound && response.getStatusCode().value() == 404) {
					return null;
				}
				if (!response.getStatusCode().is2xxSuccessful()) {
					throw new IllegalStateException("KOPIS request failed");
				}
				byte[] xml = response.getBody().readNBytes(MAX_RESPONSE_BYTES + 1);
				if (xml.length > MAX_RESPONSE_BYTES) {
					throw new IllegalArgumentException("KOPIS response is too large");
				}
				return parser.apply(xml);
			});
		}
		catch (RuntimeException ex) {
			// Upstream exception messages may contain the service key in the request URL.
			throw new V1ApiException(HttpStatus.BAD_GATEWAY, "KOPIS_UNAVAILABLE", "KOPIS performances are unavailable");
		}
	}

	public record Performance(String kopisId, String concertName, LocalDate startDate, LocalDate endDate,
			String venue, String posterImageUrl) {
	}

	public record PerformanceDetail(Performance performance, String cast, String schedule) {
	}
}
