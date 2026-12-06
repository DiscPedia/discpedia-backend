package com.discpedia.service.kopis;

import com.discpedia.config.KopisProperties;
import com.discpedia.exception.V1ApiException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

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
		if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
			throw new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "KOPIS_NOT_CONFIGURED", "KOPIS API key is not configured");
		}
		try {
			return client.get().uri(builder -> {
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
			}).accept(MediaType.APPLICATION_XML).exchange((request, response) -> {
				if (!response.getStatusCode().is2xxSuccessful()) {
					throw new IllegalStateException("KOPIS request failed");
				}
				byte[] xml = response.getBody().readNBytes(MAX_RESPONSE_BYTES + 1);
				if (xml.length > MAX_RESPONSE_BYTES) {
					throw new IllegalArgumentException("KOPIS response is too large");
				}
				return KopisResponse.parse(xml);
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
}
