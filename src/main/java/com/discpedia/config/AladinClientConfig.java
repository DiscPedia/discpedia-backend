package com.discpedia.config;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.client.support.HttpRequestWrapper;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class AladinClientConfig {

	@Bean
	@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "aladin")
	RestClient aladinRestClient(AladinProperties properties) {
		return restClient(properties.getMusicNewReleases().getTimeout());
	}

	@Bean
	@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "aladin")
	RestClient aladinUsedMusicRestClient(AladinProperties properties) {
		return restClient(properties.getUsedMusic().getTimeout());
	}

	private static RestClient restClient(Duration timeout) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(timeout);
		requestFactory.setReadTimeout(timeout);
		return RestClient.builder()
				.requestFactory(requestFactory)
				.requestInterceptor((request, body, execution) -> {
					URI uri = request.getURI();
					// Keep legacy HTTP settings compatible without following cross-scheme redirects.
					if ("http".equalsIgnoreCase(uri.getScheme())
							&& "www.aladin.co.kr".equalsIgnoreCase(uri.getHost())
							&& uri.getPort() == -1
							&& uri.getRawPath() != null
							&& uri.getRawPath().startsWith("/ttb/api/")) {
						URI httpsUri = URI.create("https" + uri.toASCIIString().substring(4));
						return execution.execute(new HttpRequestWrapper(request) {
							@Override
							public URI getURI() {
								return httpsUri;
							}
						}, body);
					}
					return execution.execute(request, body);
				})
				.build();
	}

	@Bean
	ObjectMapper objectMapper() {
		return new ObjectMapper();
	}
}
