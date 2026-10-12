package com.discpedia.config;

import java.time.Duration;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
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
		// Aladin can label its output=JS JSON response as text/html.
		JacksonJsonHttpMessageConverter htmlJsonConverter = new JacksonJsonHttpMessageConverter();
		htmlJsonConverter.setSupportedMediaTypes(List.of(MediaType.TEXT_HTML));
		return RestClient.builder()
				.requestFactory(requestFactory)
				.configureMessageConverters(converters -> converters
						.registerDefaults()
						.addCustomConverter(htmlJsonConverter))
				.build();
	}

	@Bean
	ObjectMapper objectMapper() {
		return new ObjectMapper();
	}
}
