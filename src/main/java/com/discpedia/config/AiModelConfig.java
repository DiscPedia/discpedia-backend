package com.discpedia.config;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
class AiModelConfig {

	@Bean
	RestClient aiModelRestClient(@Value("${app.ai.base-url:https://api.openai.com/v1}") URI baseUrl,
			@Value("${app.ai.timeout:12s}") Duration timeout) {
		if (!"https".equalsIgnoreCase(baseUrl.getScheme()) || baseUrl.getHost() == null
				|| baseUrl.getUserInfo() != null || baseUrl.getQuery() != null || baseUrl.getFragment() != null) {
			throw new IllegalArgumentException("AI model base URL must be an HTTPS API base URL");
		}
		var httpClient = HttpClient.newBuilder()
				.connectTimeout(timeout)
				.followRedirects(HttpClient.Redirect.NEVER)
				.build();
		var requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(timeout);
		return RestClient.builder()
				.baseUrl(baseUrl.toString())
				.requestFactory(requestFactory)
				.build();
	}
}
