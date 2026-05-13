package com.discpedia.service.aladin;

import static org.assertj.core.api.Assertions.assertThat;

import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

class AladinUsedMusicResponseTests {

	@Test
	void readsUsedMusicListResponseWithSubInfo() throws JacksonException {
		String json = """
				{
					"totalResults": 17541,
					"startIndex": 1,
					"itemsPerPage": 10,
					"item": [
						{
							"title": "[중고] [수입][LP] Kaori Momoi - Kaori Momoi Live [Gatefold] [2LP]",
							"link": "https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=393132321",
							"author": "",
							"isbn": "U295873329",
							"itemId": 393132321,
							"priceSales": 10000,
							"priceStandard": 70900,
							"mallType": "USED",
							"cover": "https://image.aladin.co.kr/product/39313/23/coversum/scm123780796463.jpg",
							"categoryName": "중고샵>음반>LP>팝",
							"publisher": "알라딘(디폴트)",
							"subInfo": {
								"usedType": "userUsed",
								"newBookList": [
									{
										"itemId": 393132320,
										"isbn": "U285873329",
										"priceSales": 10000,
										"link": "https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=393132320"
									}
								]
							}
						}
					]
				}
				""";

		AladinUsedMusicResponse response = new ObjectMapper().readValue(json, AladinUsedMusicResponse.class);

		assertThat(response.totalResults()).isEqualTo(17541);
		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).mallType()).isEqualTo("USED");
		assertThat(response.items().get(0).usedType()).isEqualTo("userUsed");
		assertThat(response.items().get(0).subInfo().get("newBookList").get(0).get("itemId").asLong())
				.isEqualTo(393132320L);
	}

	@Test
	void readsUsedMusicDetailResponseWithUsedList() throws JacksonException {
		String json = """
				{
					"item": [
						{
							"title": "[중고] Team Baby LP",
							"link": "https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=393132321",
							"author": "검정치마",
							"pubDate": "2017-05-30",
							"description": "상세 설명",
							"isbn": "U123",
							"isbn13": "",
							"itemId": 393132321,
							"priceSales": 39000,
							"priceStandard": 55000,
							"mallType": "USED",
							"stockStatus": "",
							"mileage": 0,
							"cover": "https://image.aladin.co.kr/product/39313/23/coversum/example.jpg",
							"categoryName": "중고샵>음반>LP>가요",
							"publisher": "알라딘(디폴트)",
							"salesPoint": 31,
							"adult": false,
							"customerReviewRank": 0,
							"subInfo": {
								"usedType": "userUsed",
								"usedList": {
									"userUsed": {
										"itemCount": 1,
										"minPrice": 39000,
										"link": "https://www.aladin.co.kr/shop/UsedShop/wuseditemall.aspx?ItemId=393132321"
									}
								}
							}
						}
					]
				}
				""";

		AladinUsedMusicResponse response = new ObjectMapper().readValue(json, AladinUsedMusicResponse.class);

		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).description()).isEqualTo("상세 설명");
		assertThat(response.items().get(0).usedType()).isEqualTo("userUsed");
		assertThat(response.items().get(0).subInfo().get("usedList").get("userUsed").get("minPrice").asInt())
				.isEqualTo(39000);
	}
}
