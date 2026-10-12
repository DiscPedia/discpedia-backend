package com.discpedia.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import java.net.URI;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class AladinClientConfigTests {

	private static final String ENDPOINT = "https://www.aladin.co.kr/ttb/api/ItemList.aspx?ttbkey=test-key&Query=%EA%B2%80%EC%A0%95%EC%B9%98%EB%A7%88";
	private final AladinClientConfig config = new AladinClientConfig();
	private final AladinProperties properties = new AladinProperties();

	@ParameterizedTest
	@ValueSource(strings = {"http", "https"})
	void requestsAlbumJsonOverHttpsAndPreservesEncodedQuery(String configuredScheme) {
		RestClient.Builder builder = config.aladinRestClient(properties).mutate();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(ENDPOINT)).andRespond(withSuccess("""
				{"totalResults":1,"item":[{"itemId":123,"title":"검정치마 음반"}]}
				""", MediaType.APPLICATION_JSON));

		AladinMusicReleaseResponse response = builder.build().get().uri(URI.create(endpoint(configuredScheme)))
				.retrieve().body(AladinMusicReleaseResponse.class);

		assertThat(response.totalResults()).isEqualTo(1);
		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).itemId()).isEqualTo(123L);
		assertThat(response.items().get(0).title()).isEqualTo("검정치마 음반");
		server.verify();
	}

	@ParameterizedTest
	@ValueSource(strings = {"http", "https"})
	void requestsUsedMusicJsonOverHttpsAndPreservesPriceFields(String configuredScheme) {
		RestClient.Builder builder = config.aladinUsedMusicRestClient(properties).mutate();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(ENDPOINT)).andRespond(withSuccess("""
				{"item":[{"itemId":123,"subInfo":{"usedList":{"userUsed":{"itemCount":2,"minPrice":30000}}}}]}
				""", MediaType.APPLICATION_JSON));

		AladinUsedMusicResponse response = builder.build().get().uri(URI.create(endpoint(configuredScheme)))
				.retrieve().body(AladinUsedMusicResponse.class);

		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).itemId()).isEqualTo(123L);
		var used = response.items().get(0).subInfo().path("usedList").path("userUsed");
		assertThat(used.path("itemCount").asInt()).isEqualTo(2);
		assertThat(used.path("minPrice").asInt()).isEqualTo(30000);
		server.verify();
	}

	@ParameterizedTest
	@ValueSource(booleans = {false, true})
	void rejectsActualHtmlInsteadOfReturningAnEmptyAlbumList(boolean usedMusic) {
		RestClient client = usedMusic
				? config.aladinUsedMusicRestClient(properties)
				: config.aladinRestClient(properties);
		RestClient.Builder builder = client.mutate();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(ENDPOINT)).andRespond(withSuccess(
				"<html><body>Service unavailable</body></html>", MediaType.TEXT_HTML));
		Class<?> responseType = usedMusic ? AladinUsedMusicResponse.class : AladinMusicReleaseResponse.class;

		assertThatThrownBy(() -> builder.build().get().uri(URI.create(ENDPOINT))
				.retrieve().body(responseType))
				.isInstanceOf(RestClientException.class);
		server.verify();
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"http://localhost:8089/ttb/api/ItemList.aspx",
			"http://www.aladin.co.kr:8089/ttb/api/ItemList.aspx",
			"http://www.aladin.co.kr/other-api"
	})
	void preservesCustomEndpointsOutsideTheOfficialAladinApi(String endpoint) {
		RestClient.Builder builder = config.aladinRestClient(properties).mutate();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(endpoint)).andRespond(withSuccess("{\"item\":[]}", MediaType.APPLICATION_JSON));

		AladinMusicReleaseResponse response = builder.build().get().uri(endpoint)
				.retrieve().body(AladinMusicReleaseResponse.class);

		assertThat(response.items()).isEmpty();
		server.verify();
	}

	private static String endpoint(String scheme) {
		return scheme + ENDPOINT.substring(5);
	}
}
