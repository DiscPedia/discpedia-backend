package com.discpedia.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class AladinClientConfigTests {

	private static final String ENDPOINT = "http://www.aladin.co.kr/ttb/api/ItemList.aspx";
	private final AladinClientConfig config = new AladinClientConfig();
	private final AladinProperties properties = new AladinProperties();

	@ParameterizedTest
	@ValueSource(strings = {"application/json", "text/html;charset=UTF-8"})
	void readsAlbumJsonWithAladinContentTypes(String contentType) {
		RestClient.Builder builder = config.aladinRestClient(properties).mutate();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(ENDPOINT)).andRespond(withSuccess("""
				{"totalResults":1,"item":[{"itemId":123,"title":"검정치마 음반"}]}
				""", MediaType.parseMediaType(contentType)));

		AladinMusicReleaseResponse response = builder.build().get().uri(ENDPOINT)
				.retrieve().body(AladinMusicReleaseResponse.class);

		assertThat(response.totalResults()).isEqualTo(1);
		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).itemId()).isEqualTo(123L);
		assertThat(response.items().get(0).title()).isEqualTo("검정치마 음반");
		server.verify();
	}

	@ParameterizedTest
	@ValueSource(strings = {"application/json", "text/html;charset=UTF-8"})
	void readsUsedMusicJsonWithAladinContentTypes(String contentType) {
		RestClient.Builder builder = config.aladinUsedMusicRestClient(properties).mutate();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(ENDPOINT)).andRespond(withSuccess("""
				{"item":[{"itemId":123,"subInfo":{"usedList":{"userUsed":{"itemCount":2,"minPrice":30000}}}}]}
				""", MediaType.parseMediaType(contentType)));

		AladinUsedMusicResponse response = builder.build().get().uri(ENDPOINT)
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

		assertThatThrownBy(() -> builder.build().get().uri(ENDPOINT)
				.retrieve().body(responseType))
				.isInstanceOf(RestClientException.class)
				.hasCauseInstanceOf(HttpMessageNotReadableException.class);
		server.verify();
	}
}
