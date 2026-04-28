package com.discpedia.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class AladinClientConfig {

	@Bean
	RestClient aladinRestClient(AladinProperties properties) {
		Duration timeout = properties.getMusicNewReleases().getTimeout();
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
