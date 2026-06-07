package com.discpedia.service.aladin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.discpedia.config.AladinProperties;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RestClientAladinUsedMusicClientTests {

	@Test
	void fetchesLatestUsedMusicWithListApiParameters() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		AladinProperties properties = new AladinProperties();
		properties.setTtbKey("test-ttb-key");
		properties.getUsedMusic().setEndpoint("http://www.aladin.co.kr/ttb/api/ItemList.aspx");
		RestClientAladinUsedMusicClient client = new RestClientAladinUsedMusicClient(builder.build(), properties);

		server.expect(requestTo("http://www.aladin.co.kr/ttb/api/ItemList.aspx?ttbkey=test-ttb-key&QueryType=ItemNewAll&MaxResults=10&start=2&SearchTarget=Used&SubSearchTarget=Music&output=JS&Version=20131101"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(queryParam("QueryType", "ItemNewAll"))
				.andExpect(queryParam("SearchTarget", "Used"))
				.andExpect(queryParam("SubSearchTarget", "Music"))
				.andExpect(queryParam("MaxResults", "10"))
				.andExpect(queryParam("start", "2"))
				.andRespond(withSuccess("""
						{
							"totalResults": 1,
							"startIndex": 2,
							"itemsPerPage": 10,
							"item": [
								{
									"title": "[중고] Album",
									"itemId": 1,
									"mallType": "USED"
								}
							]
						}
						""", MediaType.APPLICATION_JSON));

		AladinUsedMusicResponse response = client.fetchLatestUsedMusic(2, 10);

		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).itemId()).isEqualTo(1L);
		server.verify();
	}

	@Test
	void fetchesLatestUsedMusicWithCategoryIdWhenProvided() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		AladinProperties properties = new AladinProperties();
		properties.setTtbKey("test-ttb-key");
		properties.getUsedMusic().setEndpoint("http://www.aladin.co.kr/ttb/api/ItemList.aspx");
		RestClientAladinUsedMusicClient client = new RestClientAladinUsedMusicClient(builder.build(), properties);

		server.expect(requestTo("http://www.aladin.co.kr/ttb/api/ItemList.aspx?ttbkey=test-ttb-key&QueryType=ItemNewAll&MaxResults=20&start=1&SearchTarget=Used&SubSearchTarget=Music&CategoryId=6752&output=JS&Version=20131101"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(queryParam("CategoryId", "6752"))
				.andRespond(withSuccess("""
						{
							"totalResults": 0,
							"startIndex": 1,
							"itemsPerPage": 20,
							"item": []
						}
						""", MediaType.APPLICATION_JSON));

		AladinUsedMusicResponse response = client.fetchLatestUsedMusic(1, 20, 6752);

		assertThat(response.items()).isEmpty();
		server.verify();
	}

	@Test
	void fetchesUsedMusicDetailWithLookupApiParameters() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		AladinProperties properties = new AladinProperties();
		properties.setTtbKey("test-ttb-key");
		properties.getUsedMusic().setLookupEndpoint("http://www.aladin.co.kr/ttb/api/ItemLookUp.aspx");
		RestClientAladinUsedMusicClient client = new RestClientAladinUsedMusicClient(builder.build(), properties);

		server.expect(requestTo("http://www.aladin.co.kr/ttb/api/ItemLookUp.aspx?ttbkey=test-ttb-key&ItemId=393132321&ItemIdType=ItemId&OptResult=usedList&output=JS&Version=20131101"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(queryParam("ItemId", "393132321"))
				.andExpect(queryParam("ItemIdType", "ItemId"))
				.andExpect(queryParam("OptResult", "usedList"))
				.andRespond(withSuccess("""
						{
							"item": [
								{
									"title": "[중고] Album",
									"itemId": 393132321,
									"mallType": "USED"
								}
							]
						}
						""", MediaType.APPLICATION_JSON));

		AladinUsedMusicResponse response = client.fetchUsedMusicDetail(393132321L);

		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).itemId()).isEqualTo(393132321L);
		server.verify();
	}
}
