package com.discpedia.service.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.exception.V1ApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class Yes24CatalogClientTests {

	private MockRestServiceServer server;
	private Yes24CatalogClient client;
	private LegacyAlbumSnapshots legacy;

	@BeforeEach
	void setUp() {
		var builder = RestClient.builder().baseUrl("https://apis.yes24.com/v1");
		server = MockRestServiceServer.bindTo(builder).build();
		legacy = mock(LegacyAlbumSnapshots.class);
		client = new Yes24CatalogClient(builder.build(), "test-key", legacy);
	}

	@AfterEach
	void verifyRequests() {
		server.verify();
	}

	@Test
	void respectsOffsetsWithinAnUpstreamPageAndKeepsIdsSeparateFromAladin() {
		server.expect(request -> assertThat(request.getURI().getRawQuery()).contains("query=A%2BB"))
				.andExpect(queryParam("category", "MUSIC"))
				.andExpect(queryParam("page", "1"))
				.andExpect(queryParam("pageSize", "2"))
				.andExpect(header("X-Api-Key", "test-key"))
				.andRespond(withSuccess(page(3, 10, 11), org.springframework.http.MediaType.APPLICATION_JSON));
		server.expect(queryParam("page", "2"))
				.andRespond(withSuccess(page(3, 12), org.springframework.http.MediaType.APPLICATION_JSON));

		var result = client.search("A+B", 2, 1);

		assertThat(result.total()).isEqualTo(3);
		assertThat(result.items()).extracting(CatalogAlbum::id)
				.containsExactly(CatalogAlbumId.fromYes24(11), CatalogAlbumId.fromYes24(12));
		verifyNoInteractions(legacy);
	}

	@Test
	void mapsVerifiedYes24FieldsAndRejectsUnrelatedProductIds() {
		server.expect(queryParam("searchType", "ItemId"))
				.andExpect(queryParam("query", "201048079"))
				.andExpect(queryParam("detail", "Y"))
				.andRespond(withSuccess("""
						{"success":true,"data":{"totalCount":1,"items":[{
							"itemId":201048079,"title":"Day, One day","author":"미노이","goodsType":"LP",
							"goodsSortNm":"CD/LP-가요 LP","publishDate":"20270107","itemStatus":"예약판매",
							"salePrice":37600.00,"shopPrice":46400,"addOnLink":"https://example.com/secret"
						}]}}
						""", org.springframework.http.MediaType.APPLICATION_JSON));

		var album = client.findAlbum(CatalogAlbumId.fromYes24(201048079)).orElseThrow();
		assertThat(album.mediaType()).isEqualTo(MediaType.LP);
		assertThat(album.releaseDate()).isEqualTo("2027-01-07");
		assertThat(album.stockStatus()).isEqualTo("예약판매");
		assertThat(album.salePrice()).isEqualTo(37600);
	}

	@Test
	void distinguishesEmptySearchFromProviderErrors() {
		server.expect(queryParam("query", "missing"))
				.andRespond(withStatus(HttpStatus.NOT_FOUND).body("""
						{"success":false,"errorCode":"SEARCH_001","data":null}
						""").contentType(org.springframework.http.MediaType.APPLICATION_JSON));
		server.expect(queryParam("query", "unavailable"))
				.andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).body("""
						{"success":false,"errorCode":"RATE_001","message":"test-key"}
						""").contentType(org.springframework.http.MediaType.APPLICATION_JSON));

		assertThat(client.search("missing", 5, 0).items()).isEmpty();
		assertThatThrownBy(() -> client.search("unavailable", 5, 0))
				.isInstanceOfSatisfying(V1ApiException.class, error -> {
					assertThat(error.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
					assertThat(error.getMessage()).doesNotContain("test-key");
				});
	}

	private static String page(int total, long... ids) {
		String items = java.util.Arrays.stream(ids)
				.mapToObj(id -> "{\"itemId\":" + id + ",\"title\":\"Album\",\"goodsType\":\"CD\"}")
				.collect(java.util.stream.Collectors.joining(","));
		return "{\"success\":true,\"data\":{\"totalCount\":" + total + ",\"items\":[" + items + "]}}";
	}
}
