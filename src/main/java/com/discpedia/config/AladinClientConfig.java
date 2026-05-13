package com.discpedia.config;

import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class AladinClientConfig {

	@Bean
	RestClient aladinRestClient(AladinProperties properties) {
		return restClient(properties.getMusicNewReleases().getTimeout());
	}

	@Bean
	RestClient aladinUsedMusicRestClient(AladinProperties properties) {
		return restClient(properties.getUsedMusic().getTimeout());
	}

	private static RestClient restClient(Duration timeout) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(timeout);
		requestFactory.setReadTimeout(timeout);
		return RestClient.builder().requestFactory(requestFactory).build();
	}

	@Bean
	ObjectMapper objectMapper() {
		return new ObjectMapper();
	}
}
