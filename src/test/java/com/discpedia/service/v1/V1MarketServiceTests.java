package com.discpedia.service.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.discpedia.dto.aladin.AladinUsedMusicItem;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.exception.V1ApiException;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class V1MarketServiceTests {

	@Mock
	private AladinUsedMusicClient aladinUsedMusicClient;

	@Test
	void returnsLatestUsedMusicFromAladin() throws Exception {
		V1MarketService service = new V1MarketService(aladinUsedMusicClient);
		when(aladinUsedMusicClient.fetchLatestUsedMusic(1, 20)).thenReturn(new AladinUsedMusicResponse(
				17541,
				1,
				20,
				List.of(item(
						"[중고] [수입][LP] Kaori Momoi - Kaori Momoi Live [Gatefold] [2LP]",
						393132321L,
						"",
						10000,
						70900,
						"중고샵>음반>LP>팝",
						"알라딘(디폴트)",
						"""
								{
									"usedType": "userUsed"
								}
								"""))));

		var response = service.marketAlbums(0, 20);

		assertThat(response.totalItems()).isEqualTo(17541);
		assertThat(response.totalPages()).isEqualTo(878);
		assertThat(response.hasNext()).isTrue();
		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).aladinItemId()).isEqualTo(393132321L);
		assertThat(response.items().get(0).title()).isEqualTo("[수입][LP] Kaori Momoi - Kaori Momoi Live [Gatefold] [2LP]");
		assertThat(response.items().get(0).artistName()).isEqualTo("");
		assertThat(response.items().get(0).mediaType()).isEqualTo(MediaType.LP);
		assertThat(response.items().get(0).usedPrice()).isEqualTo(10000);
		assertThat(response.items().get(0).originalPrice()).isEqualTo(70900);
		assertThat(response.items().get(0).usedType()).isEqualTo("userUsed");
	}

	@Test
	void clampsPageAndSizeAndMapsUnknownMediaTypeSafely() throws Exception {
		V1MarketService service = new V1MarketService(aladinUsedMusicClient);
		when(aladinUsedMusicClient.fetchLatestUsedMusic(1, 50)).thenReturn(new AladinUsedMusicResponse(
				1,
				1,
				50,
				List.of(item(
						null,
						null,
						null,
						null,
						null,
						null,
						null,
						null))));

		var response = service.marketAlbums(-1, 500);

		assertThat(response.page()).isZero();
		assertThat(response.size()).isEqualTo(50);
		assertThat(response.items().get(0).mediaType()).isEqualTo(MediaType.ETC);
		assertThat(response.items().get(0).usedPrice()).isZero();
		assertThat(response.items().get(0).originalPrice()).isZero();
		assertThat(response.items().get(0).usedType()).isNull();
	}

	@Test
	void returnsUsedMusicDetailFromAladin() throws Exception {
		V1MarketService service = new V1MarketService(aladinUsedMusicClient);
		when(aladinUsedMusicClient.fetchUsedMusicDetail(393132321L)).thenReturn(new AladinUsedMusicResponse(
				0,
				0,
				0,
				List.of(item(
						"[중고] Team Baby LP",
						393132321L,
						"검정치마",
						39000,
						55000,
						"중고샵>음반>LP>가요",
						"알라딘(디폴트)",
						"""
								{
									"usedType": "userUsed",
									"usedList": {
										"userUsed": {
											"minPrice": 39000
										}
									}
								}
								"""))));

		var response = service.marketAlbum(393132321L);

		assertThat(response.aladinItemId()).isEqualTo(393132321L);
		assertThat(response.title()).isEqualTo("Team Baby LP");
		assertThat(response.artistName()).isEqualTo("검정치마");
		assertThat(response.mediaType()).isEqualTo(MediaType.LP);
		assertThat(response.usedPrice()).isEqualTo(39000);
		assertThat(response.originalPrice()).isEqualTo(55000);
		assertThat(response.description()).isEqualTo("Description");
		assertThat(response.pubDate()).isEqualTo("2026-05-13");
		assertThat(response.isbn()).isEqualTo("U123");
		assertThat(response.subInfo().get("usedList").get("userUsed").get("minPrice").asInt()).isEqualTo(39000);
	}

	@Test
	void throwsNotFoundWhenAladinDetailHasNoItem() {
		V1MarketService service = new V1MarketService(aladinUsedMusicClient);
		when(aladinUsedMusicClient.fetchUsedMusicDetail(393132321L)).thenReturn(new AladinUsedMusicResponse(
				0,
				0,
				0,
				List.of()));

		assertThatThrownBy(() -> service.marketAlbum(393132321L))
				.isInstanceOf(V1ApiException.class)
				.extracting("errorCode")
				.isEqualTo("MARKET_ALBUM_NOT_FOUND");
	}

	private static AladinUsedMusicItem item(
			String title,
			Long itemId,
			String author,
			Integer priceSales,
			Integer priceStandard,
			String categoryName,
			String publisher,
			String subInfoJson) throws Exception {
		return new AladinUsedMusicItem(
				title,
				"https://example.com/" + itemId,
				author,
				"2026-05-13",
				"Description",
				"U123",
				"",
				itemId,
				priceSales,
				priceStandard,
				"USED",
				"",
				0,
				"https://example.com/cover.jpg",
				1,
				categoryName,
				publisher,
				0,
				false,
				0,
				subInfoJson == null ? null : new ObjectMapper().readTree(subInfoJson));
	}
}
