package com.discpedia.service.aladin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.discpedia.config.AladinProperties;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RestClientAladinMusicReleaseClientTests {

	@Test
	void fetchesMusicNewReleasesWithListApiParameters() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		AladinProperties properties = new AladinProperties();
		properties.setTtbKey("test-ttb-key");
		properties.getMusicNewReleases().setEndpoint("http://www.aladin.co.kr/ttb/api/ItemList.aspx");
		RestClientAladinMusicReleaseClient client =
				new RestClientAladinMusicReleaseClient(builder.build(), properties);

		server.expect(requestTo("http://www.aladin.co.kr/ttb/api/ItemList.aspx?ttbkey=test-ttb-key&QueryType=ItemNewAll&MaxResults=10&start=2&SearchTarget=Music&output=JS&Version=20131101"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(queryParam("QueryType", "ItemNewAll"))
				.andExpect(queryParam("SearchTarget", "Music"))
				.andExpect(queryParam("MaxResults", "10"))
				.andExpect(queryParam("start", "2"))
				.andRespond(withSuccess("""
						{
							"item": [
								{
									"title": "Album",
									"itemId": 1,
									"mallType": "MUSIC"
								}
							]
						}
						""", MediaType.APPLICATION_JSON));

		AladinMusicReleaseResponse response = client.fetchMusicNewReleases(2, 10);

		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).itemId()).isEqualTo(1L);
		server.verify();
	}

	@Test
	void fetchesMusicReleaseDetailWithLookupApiParameters() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		AladinProperties properties = new AladinProperties();
		properties.setTtbKey("test-ttb-key");
		properties.getMusicNewReleases().setLookupEndpoint("http://www.aladin.co.kr/ttb/api/ItemLookUp.aspx");
		RestClientAladinMusicReleaseClient client =
				new RestClientAladinMusicReleaseClient(builder.build(), properties);

		server.expect(requestTo("http://www.aladin.co.kr/ttb/api/ItemLookUp.aspx?ttbkey=test-ttb-key&ItemId=111222333&ItemIdType=ItemId&output=JS&Version=20131101"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(queryParam("ItemId", "111222333"))
				.andExpect(queryParam("ItemIdType", "ItemId"))
				.andExpect(queryParam("output", "JS"))
				.andExpect(queryParam("Version", "20131101"))
				.andRespond(withSuccess("""
						{
							"item": [
								{
									"title": "Album",
									"itemId": 111222333,
									"mallType": "MUSIC"
								}
							]
						}
						""", MediaType.APPLICATION_JSON));

		AladinMusicReleaseResponse response = client.fetchMusicReleaseDetail(111222333L);

		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).itemId()).isEqualTo(111222333L);
		server.verify();
	}
}
