package com.discpedia.config;

import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
class KopisClientConfig {

	@Bean
	RestClient kopisRestClient(KopisProperties properties) {
		var httpClient = HttpClient.newBuilder()
				.connectTimeout(properties.getTimeout())
				.followRedirects(HttpClient.Redirect.NEVER)
				.build();
		var requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(properties.getTimeout());
		return RestClient.builder()
				.baseUrl("https://kopis.or.kr/openApi/restful")
				.requestFactory(requestFactory)
				.build();
	}
}
