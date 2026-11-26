package com.discpedia.service.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.discpedia.dto.aladin.AladinUsedMusicItem;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import java.util.List;
import java.util.Optional;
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
		V1MarketService service = new V1MarketService(aladinUsedMusicClient, Optional.empty());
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
		V1MarketService service = new V1MarketService(aladinUsedMusicClient, Optional.empty());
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
	void scansAdditionalUsedMusicPagesWhenFilteringByMediaTypeOnly() throws Exception {
		V1MarketService service = new V1MarketService(aladinUsedMusicClient, Optional.empty());
		when(aladinUsedMusicClient.fetchLatestUsedMusic(1, 1)).thenReturn(new AladinUsedMusicResponse(
				2,
				1,
				1,
				List.of(item(
						"[중고] Classic CD",
						100L,
						"Artist",
						10000,
						20000,
						"중고샵>음반>CD>클래식",
						"알라딘(디폴트)",
						null))));
		when(aladinUsedMusicClient.fetchLatestUsedMusic(2, 1)).thenReturn(new AladinUsedMusicResponse(
				2,
				2,
				1,
				List.of(item(
						"[중고] Rock LP",
						200L,
						"Artist",
						12000,
						25000,
						"중고샵>음반>LP>록",
						"알라딘(디폴트)",
						null))));

		var response = service.marketAlbums(MediaType.LP, null, 0, 1);

		assertThat(response.items()).singleElement().satisfies(item -> {
			assertThat(item.aladinItemId()).isEqualTo(200L);
			assertThat(item.mediaType()).isEqualTo(MediaType.LP);
		});
		assertThat(response.hasNext()).isFalse();
	}

	@Test
	void filtersUsedMusicByGenreCategoryIdsAndMediaTypeWithDeduplication() throws Exception {
		V1MarketService service = new V1MarketService(aladinUsedMusicClient, Optional.empty());
		when(aladinUsedMusicClient.fetchLatestUsedMusic(1, 20, 6752)).thenReturn(new AladinUsedMusicResponse(
				2,
				1,
				20,
				List.of(
						item(
								"[중고] Indie Rock LP",
								111L,
								"Artist",
								10000,
								20000,
								"중고샵>음반>LP>록/모던록/얼터너티브",
								"알라딘(디폴트)",
								"""
										{
											"usedType": "userUsed"
										}
										"""),
						item(
								"[중고] Indie Rock CD",
								222L,
								"Artist",
								9000,
								18000,
								"중고샵>음반>CD>록/모던록/얼터너티브",
								"알라딘(디폴트)",
								null))));
		when(aladinUsedMusicClient.fetchLatestUsedMusic(1, 20, 5925)).thenReturn(new AladinUsedMusicResponse(
				1,
				1,
				20,
				List.of(item(
						"[중고] Indie Rock LP",
						111L,
						"Artist",
						10000,
						20000,
						"중고샵>음반>LP>인디음악",
						"알라딘(디폴트)",
						null))));
		when(aladinUsedMusicClient.fetchLatestUsedMusic(1, 20, 5922)).thenReturn(new AladinUsedMusicResponse(
				0,
				1,
				20,
				List.of()));
		when(aladinUsedMusicClient.fetchLatestUsedMusic(1, 20, 9282)).thenReturn(new AladinUsedMusicResponse(
				0,
				1,
				20,
				List.of()));
		when(aladinUsedMusicClient.fetchLatestUsedMusic(1, 20, 6287)).thenReturn(new AladinUsedMusicResponse(
				0,
				1,
				20,
				List.of()));

		var response = service.marketAlbums(MediaType.LP, MusicGenre.INDIE_ROCK, 0, 20);

		assertThat(response.items()).singleElement().satisfies(item -> {
			assertThat(item.aladinItemId()).isEqualTo(111L);
			assertThat(item.mediaType()).isEqualTo(MediaType.LP);
		});
		assertThat(response.totalItems()).isEqualTo(1);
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
