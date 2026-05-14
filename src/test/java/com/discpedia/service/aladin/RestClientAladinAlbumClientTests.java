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

class RestClientAladinAlbumClientTests {

	@Test
	void searchesAlbumsWithAladinMusicSearchParameters() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		AladinProperties properties = new AladinProperties();
		properties.setTtbKey("test-ttb-key");
		properties.getAlbums().setSearchEndpoint("http://www.aladin.co.kr/ttb/api/ItemSearch.aspx");
		RestClientAladinAlbumClient client = new RestClientAladinAlbumClient(builder.build(), properties);

		server.expect(requestTo("http://www.aladin.co.kr/ttb/api/ItemSearch.aspx?ttbkey=test-ttb-key&Query=team%20baby%20%EA%B2%80%EC%A0%95%EC%B9%98%EB%A7%88&QueryType=Keyword&MaxResults=10&start=1&SearchTarget=Music&Sort=Accuracy&Cover=Big&output=JS&Version=20131101"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(queryParam("QueryType", "Keyword"))
				.andExpect(queryParam("SearchTarget", "Music"))
				.andExpect(queryParam("Cover", "Big"))
				.andExpect(queryParam("Version", "20131101"))
				.andRespond(withSuccess("""
						{
						  "totalResults": 1,
						  "startIndex": 1,
						  "itemsPerPage": 10,
						  "query": "team baby 검정치마",
						  "item": [
						    {
						      "title": "Team Baby LP",
						      "author": "검정치마",
						      "itemId": 111222333,
						      "mallType": "MUSIC"
						    }
						  ]
						}
						""", MediaType.APPLICATION_JSON));

		AladinMusicReleaseResponse response = client.searchAlbums("team baby 검정치마", 1, 10, "Accuracy");

		assertThat(response.totalResults()).isEqualTo(1);
		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).itemId()).isEqualTo(111222333L);
		server.verify();
	}

	@Test
	void fetchesAlbumDetailWithItemIdLookupParameters() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		AladinProperties properties = new AladinProperties();
		properties.setTtbKey("test-ttb-key");
		properties.getAlbums().setLookupEndpoint("http://www.aladin.co.kr/ttb/api/ItemLookUp.aspx");
		RestClientAladinAlbumClient client = new RestClientAladinAlbumClient(builder.build(), properties);

		server.expect(requestTo("http://www.aladin.co.kr/ttb/api/ItemLookUp.aspx?ttbkey=test-ttb-key&ItemId=111222333&ItemIdType=ItemId&Cover=Big&output=JS&Version=20131101"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(queryParam("ItemId", "111222333"))
				.andExpect(queryParam("ItemIdType", "ItemId"))
				.andExpect(queryParam("Cover", "Big"))
				.andExpect(queryParam("Version", "20131101"))
				.andRespond(withSuccess("""
						{
						  "item": [
						    {
						      "title": "Team Baby LP",
						      "author": "검정치마",
						      "itemId": 111222333,
						      "mallType": "MUSIC"
						    }
						  ]
						}
						""", MediaType.APPLICATION_JSON));

		AladinMusicReleaseResponse response = client.fetchAlbumDetail(111222333L);

		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).itemId()).isEqualTo(111222333L);
		server.verify();
	}
}
