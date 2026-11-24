package com.discpedia.controller.v1;

import static com.discpedia.dto.v1.ApiEnums.MediaType.LP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.entity.PortfolioSnapshotEntity;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.AladinMusicReleaseRepository;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.repository.PortfolioSnapshotRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.portfolio.MarketPriceCollectionService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

@SpringBootTest(properties = {"app.catalog.provider=yes24", "yes24.api-key=test-key"})
@AutoConfigureMockMvc
class V1Yes24CatalogIntegrationTests {

	private static final long YES24_ALBUM_ID = 1_000_201_048_079L;
	private static final long LEGACY_ALBUM_ID = 201_048_079L;
	private static final Instant NOW = Instant.parse("2026-11-19T03:00:00Z");
	private static final LocalDate TODAY = LocalDate.of(2026, 11, 19);
	private static final String RELEASE_PAGE = """
			{"success":true,"data":{"totalCount":2,"items":[
				{"itemId":201048079,"title":"Day, One day","author":"미노이","goodsType":"LP",
				"goodsSortNm":"CD/LP-JAZZ","publishDate":"20270107","itemStatus":"예약판매",
				"salePrice":37600,"shopPrice":46400,"cover":"https://image.yes24.com/example.jpg"},
				{"itemId":41792546,"title":"Team Baby","author":"검정치마","goodsType":"CD",
				"goodsSortNm":"CD/LP-가요-록/인디록/메탈","publishDate":"20181219"}
			]}}
			""";
	private static final String DETAIL = """
			{"success":true,"data":{"totalCount":1,"items":[
				{"itemId":201048079,"title":"Day, One day","author":"미노이","goodsType":"LP",
				"goodsSortNm":"CD/LP-JAZZ","publishDate":"20270107","itemStatus":"예약판매",
				"salePrice":37600,"shopPrice":46400}
			]}}
			""";

	private static MockRestServiceServer server;

	@Autowired
	private MockMvc mvc;
	@Autowired
	private UserRepository users;
	@Autowired
	private ReviewRepository reviews;
	@Autowired
	private MarketPriceSnapshotRepository prices;
	@Autowired
	private CollectionItemRepository collections;
	@Autowired
	private PortfolioSnapshotRepository portfolios;
	@Autowired
	private AladinMusicReleaseRepository releases;
	@Autowired
	private MarketPriceCollectionService pricesCollector;

	@TestBean(name = "yes24RestClient", methodName = "mockYes24Client")
	private RestClient restClient;

	@TestBean(name = "portfolioClock", methodName = "fixedClock")
	private Clock clock;

	static Clock fixedClock() {
		return Clock.fixed(NOW, ZoneOffset.UTC);
	}

	static RestClient mockYes24Client() {
		var builder = RestClient.builder().baseUrl("https://apis.yes24.com/v1");
		server = MockRestServiceServer.bindTo(builder).build();
		return builder.build();
	}

	@BeforeEach
	void resetServer() {
		server.reset();
	}

	@AfterEach
	void verifyRequests() {
		server.verify();
	}

	@Test
	void usesYes24IdsForNewCollectionsAndReviewsAndKeepsOldReviewsAccessible() throws Exception {
		var owner = user("yes24-migration");
		String user = owner.getId().toString();
		reviews.save(ReviewEntity.create(owner, LEGACY_ALBUM_ID, "Archived Aladin LP", "Legacy artist", null, 3.0,
				"Existing review"));
		server.expect(queryParam("category", "MUSIC"))
				.andExpect(header("X-Api-Key", "test-key"))
				.andRespond(withSuccess(RELEASE_PAGE, MediaType.APPLICATION_JSON));
		for (int i = 0; i < 3; i++) {
			server.expect(queryParam("query", "201048079")).andRespond(withSuccess(DETAIL, MediaType.APPLICATION_JSON));
		}

		mvc.perform(get("/api/v1/catalog").param("q", "미노이").with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].aladinItemId").value(YES24_ALBUM_ID))
				.andExpect(jsonPath("$.items[0].mediaType").value("LP"));
		mvc.perform(post("/api/v1/collections").with(jwt().jwt(j -> j.subject(user)))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"aladinItemId":%d,"status":"OWNED","condition":"NEW","purchasePrice":35000}
								""".formatted(YES24_ALBUM_ID)))
				.andExpect(status().isCreated());
		mvc.perform(post("/api/v1/albums/{albumId}/reviews", YES24_ALBUM_ID).with(jwt().jwt(j -> j.subject(user)))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"rating":4.5,"content":"New catalog review"}
								"""))
				.andExpect(status().isCreated());
		mvc.perform(get("/api/v1/aladin/{albumId}", YES24_ALBUM_ID).with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.reviewSummary.ratingCount").value(1))
				.andExpect(jsonPath("$.data.used.usedType").doesNotExist())
				.andExpect(jsonPath("$.data.used.usedPrice").value(0))
				.andExpect(jsonPath("$.data.releaseDate").value("2027-01-07"));
		mvc.perform(get("/api/v1/catalog/{albumId}", LEGACY_ALBUM_ID).with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.title").value("Archived Aladin LP"))
				.andExpect(jsonPath("$.data.reviewSummary.ratingCount").value(1));

		var snapshotCount = prices.count();
		var collection = pricesCollector.collectDailyPrices();
		assertThat(collection.savedCount()).isZero();
		assertThat(collection.failedCount()).isZero();
		assertThat(prices.count()).isEqualTo(snapshotCount);
		mvc.perform(get("/api/v1/portfolio/report").with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalValue").value(37600))
				.andExpect(jsonPath("$.data.fallbackCount").value(1))
				.andExpect(jsonPath("$.data.genreDistribution[0].genre").value("JAZZ"));
	}

	@Test
	@Transactional
	void includesTheNewestObservedUsedPriceAndItsDateInAlbumDetail() throws Exception {
		String user = user("yes24-used-detail").getId().toString();
		prices.save(MarketPriceSnapshotEntity.create(YES24_ALBUM_ID, TODAY.minusDays(1), 32_000, 3, NOW));
		prices.save(MarketPriceSnapshotEntity.create(YES24_ALBUM_ID, TODAY.plusDays(1), 90_000, 1, NOW));
		server.expect(queryParam("query", "201048079")).andRespond(withSuccess(DETAIL, MediaType.APPLICATION_JSON));
		server.expect(queryParam("query", "201048079")).andRespond(withSuccess(DETAIL, MediaType.APPLICATION_JSON));

		mvc.perform(get("/api/v1/catalog/{albumId}", YES24_ALBUM_ID).with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.used.usedPrice").value(32_000))
				.andExpect(jsonPath("$.data.used.listingCount").value(3))
				.andExpect(jsonPath("$.data.used.observedDate").value(TODAY.minusDays(1).toString()));

		prices.save(MarketPriceSnapshotEntity.create(YES24_ALBUM_ID, TODAY, null, 0, NOW));
		mvc.perform(get("/api/v1/catalog/{albumId}", YES24_ALBUM_ID).with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.used.usedPrice").value(0))
				.andExpect(jsonPath("$.data.used.listingCount").value(0))
				.andExpect(jsonPath("$.data.used.observedDate").value(TODAY.toString()));
	}

	@Test
	void servesFilteredInStockUsedBestsellersForBothCatalogPaths() throws Exception {
		String user = user("yes24-used-bestsellers").getId().toString();
		server.expect(queryParam("categoryId", "018001003"))
				.andExpect(queryParam("pageSize", "100"))
				.andRespond(withSuccess("""
						{"success":true,"data":{"totalCount":3,"items":[
						  {"itemId":173,"title":"Used Jazz LP","goodsType":"LP","goodsSortNm":"중고샵-음반-재즈",
						   "salePrice":15000,"shopPrice":25000,"itemStatus":"판매중"},
						  {"itemId":174,"title":"Sold Jazz LP","goodsType":"LP","goodsSortNm":"중고샵-음반-재즈",
						   "salePrice":14000,"itemStatus":"일시품절"},
						  {"itemId":175,"title":"Used Indie CD","goodsType":"CD","goodsSortNm":"중고샵-음반-인디록",
						   "salePrice":9000,"itemStatus":"판매중"}
						]}}
						""", MediaType.APPLICATION_JSON));

		mvc.perform(get("/api/v1/catalog/used").param("mediaType", "LP").param("genre", "JAZZ")
						.with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(1))
				.andExpect(jsonPath("$.data.items[0].aladinItemId").value(1_000_000_000_173L))
				.andExpect(jsonPath("$.data.items[0].usedPrice").value(15_000));
		mvc.perform(get("/api/v1/aladin/used").param("size", "1").param("page", "1")
						.with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(2))
				.andExpect(jsonPath("$.data.items[0].title").value("Used Indie CD"));
	}

	@Test
	void servesLiveAndFilteredNewReleases() throws Exception {
		String user = user("yes24-feed").getId().toString();
		long previousStoredCount = releases.count();
		server.expect(queryParam("categoryId", "003"))
				.andExpect(queryParam("pageSize", "20"))
				.andRespond(withSuccess(RELEASE_PAGE, MediaType.APPLICATION_JSON));
		server.expect(queryParam("categoryId", "003"))
				.andExpect(queryParam("pageSize", "100"))
				.andRespond(withSuccess(RELEASE_PAGE, MediaType.APPLICATION_JSON));

		mvc.perform(get("/api/v1/catalog/new-releases").with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(2));
		mvc.perform(get("/api/v1/aladin/new-releases").param("mediaType", "LP").param("genre", "JAZZ")
						.with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(1))
				.andExpect(jsonPath("$.data.items[0].aladinItemId").value(YES24_ALBUM_ID));
		mvc.perform(get("/api/v1/catalog/new-releases").param("mediaType", "CD").param("genre", "INDIE_ROCK")
						.with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(1));
		mvc.perform(get("/api/v1/catalog").param("q", "음반"))
				.andExpect(status().isUnauthorized());
		assertThat(releases.count()).isEqualTo(previousStoredCount);
	}

	@Test
	void valuesSeededLegacyAndYes24AlbumsTogetherWhenLivePricesAreUnavailable() throws Exception {
		var owner = user("yes24-portfolio-seed");
		var authenticated = jwt().jwt(j -> j.subject(owner.getId().toString()));
		mvc.perform(get("/api/v1/portfolio/report").with(authenticated))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalValue").value(0))
				.andExpect(jsonPath("$.data.valueHistory").isEmpty());

		long pricedLegacyAlbumId = 201_048_081L;
		var legacy = collections.save(CollectionItemEntity.create(owner, pricedLegacyAlbumId, "Archived alt-rock LP",
				"Legacy artist", "2020-01-01", LP, "음반>록", null,
				42000, 40000, CollectionStatus.OWNED, AlbumCondition.USED, 18000, null, null, null));
		collections.save(CollectionItemEntity.create(owner, YES24_ALBUM_ID + 1, "Wishlist LP", "Artist", null, LP,
				"음반>팝", null, 100000, 100000,
				CollectionStatus.WISHLIST, AlbumCondition.NEW, 0, null, null, null));
		LocalDate previousMonthEnd = TODAY.withDayOfMonth(1).minusDays(1);
		prices.save(MarketPriceSnapshotEntity.create(pricedLegacyAlbumId, TODAY.minusDays(1),
				32000, 1, NOW.minus(Duration.ofDays(1))));
		portfolios.save(PortfolioSnapshotEntity.create(owner, previousMonthEnd, 50000, 1, 0,
				previousMonthEnd.atStartOfDay(ZoneOffset.UTC).toInstant()));
		server.expect(queryParam("query", "201048079")).andRespond(withSuccess(DETAIL, MediaType.APPLICATION_JSON));

		mvc.perform(post("/api/v1/collections").with(authenticated).contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"aladinItemId":%d,"status":"OWNED","condition":"NEW","purchasePrice":35000}
								""".formatted(YES24_ALBUM_ID)))
				.andExpect(status().isCreated());
		mvc.perform(get("/api/v1/collections/{collectionItemId}", legacy.getId()).with(authenticated))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.marketValue.currentEstimatedPrice").value(32000));
		mvc.perform(get("/api/v1/collections/summary").with(authenticated))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalValue").value(69600))
				.andExpect(jsonPath("$.data.counts.wishlist").value(1));
		mvc.perform(get("/api/v1/portfolio/report").param("months", "2").with(authenticated))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.ownedCount").value(2))
				.andExpect(jsonPath("$.data.fallbackCount").value(1))
				.andExpect(jsonPath("$.data.totalValue").value(69600))
				.andExpect(jsonPath("$.data.changeAmount").value(19600))
				.andExpect(jsonPath("$.data.changeRate").value(39.2))
				.andExpect(jsonPath("$.data.valueHistory[0].totalValue").value(50000))
				.andExpect(jsonPath("$.data.valueHistory[1].totalValue").value(69600))
				.andExpect(jsonPath("$.data.genreDistribution[0].genre").value("INDIE_ROCK"))
				.andExpect(jsonPath("$.data.genreDistribution[1].genre").value("JAZZ"));
		assertThat(portfolios.findByUserIdAndSnapshotDate(owner.getId(), TODAY).orElseThrow().getTotalValue())
				.isEqualTo(69600);
	}

	private UserEntity user(String providerId) {
		return users.save(UserEntity.oauth("kakao", providerId, providerId + "@example.com", providerId, null));
	}
}
