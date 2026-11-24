package com.discpedia.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "yes24", matchIfMissing = true)
class Yes24ClientConfig {

	@Bean
	RestClient yes24RestClient(@Value("${yes24.timeout:5s}") Duration timeout) {
		return client("https://apis.yes24.com/v1", timeout);
	}

	@Bean
	RestClient yes24ProductRestClient(@Value("${yes24.timeout:5s}") Duration timeout) {
		return client("https://www.yes24.com", timeout);
	}

	private static RestClient client(String baseUrl, Duration timeout) {
		var httpClient = HttpClient.newBuilder()
				.connectTimeout(timeout)
				.followRedirects(HttpClient.Redirect.NEVER)
				.build();
		var requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(timeout);
		return RestClient.builder()
				.baseUrl(baseUrl)
				.requestFactory(requestFactory)
				.build();
	}
}
