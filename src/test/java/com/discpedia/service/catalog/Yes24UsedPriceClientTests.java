package com.discpedia.service.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class Yes24UsedPriceClientTests {

	@Test
	void readsOnlyTheMatchingPublicProductSummary() {
		var builder = RestClient.builder().baseUrl("https://www.yes24.com");
		var server = MockRestServiceServer.bindTo(builder).build();
		var client = new Yes24UsedPriceClient(builder.build());

		server.expect(requestTo("https://www.yes24.com/product/goods/111114968"))
				.andExpect(headerDoesNotExist("X-Api-Key"))
				.andRespond(withSuccess("""
						<a href="/Product/UsedShopHub/Hub/999">중고상품 (1개)<em class="txC_blue">100원 ~</em></a>
						<a href="https://www.yes24.com/Product/UsedShopHub/Hub/111114968" class="formatA formatLnk">
							중고상품 (2개)<br><em class="txC_blue">50,000원 ~</em><em>이동</em>
						</a>
						""", MediaType.TEXT_HTML));

		var quote = client.find(CatalogAlbumId.fromYes24(111114968)).orElseThrow();
		assertThat(quote.price()).isEqualTo(50_000);
		assertThat(quote.listingCount()).isEqualTo(2);
		assertThat(client.find(111114968)).isEmpty();
		server.verify();
	}

	@Test
	void distinguishesExplicitlyEmptySummariesFromMissingMarkup() {
		assertThat(Yes24UsedPriceClient.parse("<p>상품 정보</p>", 123)).isEmpty();
		assertThat(Yes24UsedPriceClient.parse("""
				<a href="/Product/UsedShopHub/Hub/123">중고상품 (0개)</a>
				""", 123)).hasValue(new Yes24UsedPriceClient.Quote(null, 0));
	}
}
