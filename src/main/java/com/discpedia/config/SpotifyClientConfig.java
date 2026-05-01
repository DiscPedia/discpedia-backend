package com.discpedia.config;

import java.time.Duration;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class SpotifyClientConfig {

	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}

	@Bean
	@Qualifier("spotifyApiRestClient")
	RestClient spotifyApiRestClient(SpotifyProperties properties) {
		return RestClient.builder()
				.baseUrl(properties.getApiBaseUrl())
				.requestFactory(requestFactory(properties.getTimeout()))
				.build();
	}

	@Bean
	@Qualifier("spotifyTokenRestClient")
	RestClient spotifyTokenRestClient(SpotifyProperties properties) {
		return RestClient.builder()
				.requestFactory(requestFactory(properties.getTimeout()))
				.build();
	}

	private static SimpleClientHttpRequestFactory requestFactory(Duration timeout) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(timeout);
		requestFactory.setReadTimeout(timeout);
		return requestFactory;
	}
}
