package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.entity.PortfolioSnapshotEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.repository.PortfolioSnapshotRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.v1.V1PortfolioService;
import com.discpedia.service.portfolio.MarketPriceCollectionService;
import com.discpedia.dto.aladin.AladinMusicReleaseItem;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.service.aladin.AladinMusicReleaseClient;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class V1PortfolioIntegrationTests {

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private UserRepository users;
	@Autowired
	private CollectionItemRepository collections;
	@Autowired
	private MarketPriceSnapshotRepository prices;
	@Autowired
	private PortfolioSnapshotRepository snapshots;
	@Autowired
	private V1PortfolioService portfolioService;
	@Autowired
	private MarketPriceCollectionService collector;
	@MockitoBean
	private Clock clock;
	@MockitoBean
	private AladinMusicReleaseClient albumClient;
	@MockitoBean
	private AladinUsedMusicClient usedClient;

	private static final Instant NOW = Instant.parse("2026-10-11T15:30:00Z");
	private static final LocalDate TODAY = LocalDate.of(2026, 10, 12);

	@BeforeEach
	void fixedTime() {
		when(clock.instant()).thenReturn(NOW);
		when(clock.getZone()).thenReturn(ZoneOffset.UTC);
	}

	@Test
	void displaysPreviousMarketPriceChangeInCollectionDetail() throws Exception {
		var owner = user("collection-market-detail");
		var item = collections.save(item(owner, 1009L, CollectionStatus.OWNED, "음반>팝", 55_000));
		var auth = jwt().jwt(token -> token.subject(owner.getId().toString()));
		prices.save(MarketPriceSnapshotEntity.create(1009L, TODAY.minusDays(1), 40_000, 1, NOW));

		mockMvc.perform(get("/api/v1/collections/{id}", item.getId()).with(auth))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.marketValue.currentEstimatedPrice").value(40_000))
				.andExpect(jsonPath("$.data.marketValue.priceChangeRate").doesNotExist());

		prices.save(MarketPriceSnapshotEntity.create(1009L, TODAY, 35_000, 1, NOW));
		mockMvc.perform(get("/api/v1/collections/{id}", item.getId()).with(auth))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.marketValue.priceChangeAmount").value(-5_000))
				.andExpect(jsonPath("$.data.marketValue.priceChangeRate").value(-12.5));
	}

	@Test
	void collectionListComparesLatestAndPreviousValidPricesAndNullsMissingComparison() throws Exception {
		var owner = user("collection-market-change");
		collections.save(item(owner, 1007L, CollectionStatus.OWNED, "음반>팝", 50_000));
		collections.save(item(owner, 1008L, CollectionStatus.OWNED, "음반>팝", 30_000));
		prices.save(MarketPriceSnapshotEntity.create(1007L, TODAY.minusDays(2), 40_000, 1, NOW));
		prices.save(MarketPriceSnapshotEntity.create(1007L, TODAY.minusDays(1), null, 0, NOW));
		prices.save(MarketPriceSnapshotEntity.create(1007L, TODAY, 32_000, 1, NOW));
		prices.save(MarketPriceSnapshotEntity.create(1008L, TODAY, 29_000, 1, NOW));
		var auth = jwt().jwt(token -> token.subject(owner.getId().toString()));

		mockMvc.perform(get("/api/v1/collections").param("sort", "id,asc").with(auth))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].currentEstimatedPrice").value(32_000))
				.andExpect(jsonPath("$.data.items[0].priceChangeAmount").value(-8_000))
				.andExpect(jsonPath("$.data.items[0].priceChangeRate").value(-20.0))
				.andExpect(jsonPath("$.data.items[1].currentEstimatedPrice").value(29_000))
				.andExpect(jsonPath("$.data.items[1].priceChangeAmount").doesNotExist());
	}

	@Test
	void returnsOwnedValueGenreCountsAndMonthlyHistoryWithoutWishlistOrOtherUsers() throws Exception {
		UserEntity user = user("portfolio-owner");
		collections.save(item(user, 1001L, CollectionStatus.OWNED, "음반>록", 50000));
		collections.save(item(user, 1002L, CollectionStatus.OWNED, "음반>재즈", 40000));
		collections.save(item(user, 1003L, CollectionStatus.WISHLIST, "음반>팝", 900000));
		collections.save(item(user("other-owner"), 1004L, CollectionStatus.OWNED, "음반>팝", 100000));
		prices.save(MarketPriceSnapshotEntity.create(1001L, TODAY.minusDays(2), 30000, 1, NOW.minusSeconds(100)));
		prices.save(MarketPriceSnapshotEntity.create(1001L, TODAY, null, 0, NOW));
		prices.save(MarketPriceSnapshotEntity.create(1001L, TODAY.plusDays(1), 90000, 1, NOW));
		snapshots.save(PortfolioSnapshotEntity.create(user, LocalDate.of(2026, 9, 2), 60000, 2, 0, NOW));
		snapshots.save(PortfolioSnapshotEntity.create(user, LocalDate.of(2026, 9, 30), 80000, 2, 0, NOW));

		mockMvc.perform(get("/api/v1/portfolio/report").with(jwt().jwt(j -> j.subject(user.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalValue").value(70000))
				.andExpect(jsonPath("$.data.ownedCount").value(2))
				.andExpect(jsonPath("$.data.fallbackCount").value(1))
				.andExpect(jsonPath("$.data.changeAmount").value(-10000))
				.andExpect(jsonPath("$.data.changeRate").value(-12.5))
				.andExpect(jsonPath("$.data.valueHistory.length()").value(2))
				.andExpect(jsonPath("$.data.valueHistory[0].totalValue").value(80000))
				.andExpect(jsonPath("$.data.valueHistory[1].snapshotDate").value("2026-10-12"))
				.andExpect(jsonPath("$.data.genreDistribution[0].genre").value("INDIE_ROCK"))
				.andExpect(jsonPath("$.data.genreDistribution[0].percentage").value(50.0))
				.andExpect(jsonPath("$.data.genreDistribution[1].genre").value("JAZZ"));
		mockMvc.perform(get("/api/v1/collections/summary").with(jwt().jwt(j -> j.subject(user.getId().toString()))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.totalValue").value(70000));
		mockMvc.perform(get("/api/v1/collections").with(jwt().jwt(j -> j.subject(user.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[?(@.album.aladinItemId == 1001)].currentEstimatedPrice").value(30000));
	}

	@Test
	void updatesTodaysSnapshotAfterDeletionButPreservesPastValueAndDoesNotDuplicateToday() throws Exception {
		UserEntity user = user("portfolio-deletion");
		CollectionItemEntity item = collections.save(item(user, 2001L, CollectionStatus.OWNED, "unknown", 50000));
		snapshots.save(PortfolioSnapshotEntity.create(user, TODAY.minusDays(1), 50000, 1, 1, NOW));
		portfolioService.recordCurrent(user.getId());
		portfolioService.recordCurrent(user.getId());

		mockMvc.perform(delete("/api/v1/collections/{id}", item.getId())
				.with(jwt().jwt(j -> j.subject(user.getId().toString())))).andExpect(status().isOk());

		assertThat(snapshots.findByUserIdAndSnapshotDate(user.getId(), TODAY).orElseThrow().getTotalValue()).isZero();
		assertThat(snapshots.findByUserIdAndSnapshotDate(user.getId(), TODAY.minusDays(1)).orElseThrow().getTotalValue())
				.isEqualTo(50000);
		assertThat(snapshots.findByUserIdAndSnapshotDateBetweenOrderBySnapshotDateAsc(user.getId(), TODAY.minusDays(1), TODAY))
				.hasSize(2);
	}

	@Test
	void handlesEmptyPortfolioAndValidatesAuthenticationAndPeriod() throws Exception {
		UserEntity user = user("portfolio-empty");
		mockMvc.perform(get("/api/v1/portfolio/report")).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/v1/portfolio/report").with(jwt().jwt(j -> j.subject("999999999"))))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/portfolio/report").param("months", "0")
				.with(jwt().jwt(j -> j.subject(user.getId().toString())))).andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/v1/portfolio/report").param("months", "25")
				.with(jwt().jwt(j -> j.subject(user.getId().toString())))).andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/v1/portfolio/report").with(jwt().jwt(j -> j.subject(user.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalValue").value(0))
				.andExpect(jsonPath("$.data.changeAmount").doesNotExist())
				.andExpect(jsonPath("$.data.changeRate").doesNotExist())
				.andExpect(jsonPath("$.data.valueHistory").isEmpty())
				.andExpect(jsonPath("$.data.genreDistribution").isEmpty());
	}

	@Test
	void recordsCreateAndStatusChangesAndClassifiesNewAlbumsByCategoryId() throws Exception {
		UserEntity user = user("portfolio-create");
		String albumJson = """
				{"itemId":3001,"title":"Album LP","author":"Artist","priceStandard":30000,
				 "priceSales":25000,"categoryId":6289,"categoryName":"음반>팝"}
				""";
		var album = new ObjectMapper().readValue(albumJson, AladinMusicReleaseItem.class);
		when(albumClient.fetchMusicReleaseDetail(3001L)).thenReturn(new AladinMusicReleaseResponse(List.of(album)));
		String request = """
				{"aladinItemId":3001,"status":"OWNED","condition":"USED","purchasePrice":50000}
				""";
		mockMvc.perform(post("/api/v1/collections").contentType(org.springframework.http.MediaType.APPLICATION_JSON).content(request)
				.with(jwt().jwt(j -> j.subject(user.getId().toString())))).andExpect(status().isCreated());
		var item = collections.findByUserId(user.getId()).get(0);
		assertThat(item.resolvedGenre()).isEqualTo(com.discpedia.dto.v1.ApiEnums.MusicGenre.JAZZ);
		assertThat(snapshots.findByUserIdAndSnapshotDate(user.getId(), TODAY).orElseThrow().getTotalValue()).isEqualTo(50000);

		mockMvc.perform(patch("/api/v1/collections/{id}", item.getId()).contentType(org.springframework.http.MediaType.APPLICATION_JSON)
				.content(request.replace("OWNED", "WISHLIST"))
				.with(jwt().jwt(j -> j.subject(user.getId().toString())))).andExpect(status().isOk());
		assertThat(snapshots.findByUserIdAndSnapshotDate(user.getId(), TODAY).orElseThrow().getOwnedCount()).isZero();
	}

	@Test
	void collectsSharedAlbumOnceAndRetriesOnlyFailedSamples() throws Exception {
		UserEntity user = user("portfolio-collector");
		collections.save(item(user, 4001L, CollectionStatus.OWNED, "음반>팝", 50000));
		collections.save(item(user, 4001L, CollectionStatus.OWNED, "음반>팝", 50000));
		collections.save(item(user, 4002L, CollectionStatus.OWNED, "음반>록", 50000));
		var response = new ObjectMapper().readValue("""
				{"item":[{"itemId":4001,"subInfo":{"usedList":{"userUsed":{"itemCount":1,"minPrice":30000}}}}]}
				""", AladinUsedMusicResponse.class);
		when(usedClient.fetchUsedMusicDetail(4001L)).thenReturn(response);
		when(usedClient.fetchUsedMusicDetail(4002L)).thenThrow(new IllegalStateException("temporary failure"))
				.thenReturn(new ObjectMapper().readValue("""
						{"item":[{"itemId":4002,"subInfo":{"usedList":{"userUsed":{"itemCount":0,"minPrice":0}}}}]}
						""", AladinUsedMusicResponse.class));

		assertThat(collector.collectDailyPrices().failedCount()).isEqualTo(1);
		assertThat(snapshots.findByUserIdAndSnapshotDate(user.getId(), TODAY).orElseThrow().getTotalValue()).isEqualTo(110000);
		collector.collectDailyPrices();
		verify(usedClient, times(1)).fetchUsedMusicDetail(4001L);
		verify(usedClient, times(2)).fetchUsedMusicDetail(4002L);
		assertThat(prices.existsByAladinItemIdAndSnapshotDate(4002L, TODAY)).isTrue();
	}

	@Test
	void usesLongTotalsAndReturnsNullRateWhenPreviousValueIsZero() throws Exception {
		UserEntity user = user("portfolio-large");
		collections.save(item(user, 5001L, CollectionStatus.OWNED, "unknown", 1500000000));
		collections.save(item(user, 5002L, CollectionStatus.OWNED, "unknown", 1500000000));
		snapshots.save(PortfolioSnapshotEntity.create(user, LocalDate.of(2026, 9, 30), 0, 0, 0, NOW));
		mockMvc.perform(get("/api/v1/portfolio/report").param("months", "1")
				.with(jwt().jwt(j -> j.subject(user.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalValue").value(3000000000L))
				.andExpect(jsonPath("$.data.changeAmount").value(3000000000L))
				.andExpect(jsonPath("$.data.changeRate").doesNotExist())
				.andExpect(jsonPath("$.data.genreDistribution[0].genre").value("ETC"))
				.andExpect(jsonPath("$.data.valueHistory.length()").value(1));
	}

	@Test
	void exposesReportInOpenApiAndRejectsOtherUsersCollectionChanges() throws Exception {
		UserEntity user = user("portfolio-access");
		var item = collections.save(item(user("portfolio-access-other"), 6001L, CollectionStatus.OWNED, "unknown", 50000));
		mockMvc.perform(delete("/api/v1/collections/{id}", item.getId())
				.with(jwt().jwt(j -> j.subject(user.getId().toString())))).andExpect(status().isNotFound());
		assertThat(snapshots.findByUserIdAndSnapshotDate(user.getId(), TODAY)).isEmpty();
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/api/v1/portfolio/report'].get.security[0].bearerAuth").isArray())
				.andExpect(jsonPath("$.components.schemas.PortfolioReportResponse.properties.totalValue.format").value("int64"))
				.andExpect(jsonPath("$.components.schemas.PortfolioReportResponse.properties.changeRate.type").isArray());
	}

	private UserEntity user(String name) {
		return users.save(UserEntity.oauth("kakao", name, name + "@example.com", name, null));
	}

	private static CollectionItemEntity item(UserEntity user, Long id, CollectionStatus status, String category, int cost) {
		return CollectionItemEntity.create(user, id, "Album", "Artist", null, MediaType.LP, category, null,
				30000, 25000, status, AlbumCondition.USED, cost, null, null, null);
	}
}
