package com.discpedia.controller.v1;

import static com.discpedia.dto.v1.ApiEnums.AlbumCondition.NEW;
import static com.discpedia.dto.v1.ApiEnums.CollectionStatus.WISHLIST;
import static com.discpedia.dto.v1.ApiEnums.MediaType.LP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.entity.ArtistEntity;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.NotificationEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.entity.UserFavoriteArtistEntity;
import com.discpedia.repository.ArtistRepository;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.NotificationRepository;
import com.discpedia.repository.NotificationSettingsRepository;
import com.discpedia.repository.ObservedNewReleaseRepository;
import com.discpedia.repository.UserFavoriteArtistRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.catalog.Yes24NotificationCollector;
import com.discpedia.service.notification.NotificationQueue;
import com.discpedia.service.notification.NotificationScheduler;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.client.RestClient;

@SpringBootTest(properties = {"app.catalog.provider=yes24", "yes24.api-key=test-key",
		"spring.datasource.url=jdbc:h2:mem:yes24-notifications;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class V1Yes24NotificationIntegrationTests {

	private static final Instant COLLECT_AT = Instant.parse("2026-11-19T18:00:00Z");
	private static final Instant PUBLISH_AT = Instant.parse("2026-11-20T00:00:00Z");
	private static final long YES24_ID_OFFSET = 1_000_000_000_000L;
	private static final String OLD_RELEASE = album(101, "밴드", "판매중");
	private static final String NEW_RELEASE = album(102, "THE  BAND (다른 표기) ", "판매중");
	private static final String RESERVATION = album(103, "밴드(The Band)", "예약판매");
	private static final String WISHLIST_RESERVATION = album(104, "다른 아티스트", "예약판매");
	private static final String MERCHANDISE = """
			{"itemId":107,"title":"Artist merchandise","author":"밴드","goodsType":"음악관련","itemStatus":"예약판매"}
			""";
	private static MockRestServiceServer server;

	@Autowired
	private MockMvc mvc;
	@Autowired
	private UserRepository users;
	@Autowired
	private ArtistRepository artists;
	@Autowired
	private UserFavoriteArtistRepository favorites;
	@Autowired
	private CollectionItemRepository collections;
	@Autowired
	private NotificationRepository notifications;
	@Autowired
	private NotificationSettingsRepository settings;
	@Autowired
	private ObservedNewReleaseRepository observedReleases;
	@Autowired
	private Yes24NotificationCollector collector;
	@Autowired
	private NotificationQueue queue;
	@MockitoBean(name = "portfolioClock")
	private Clock clock;
	@TestBean(name = "yes24RestClient", methodName = "mockYes24Client")
	private RestClient restClient;

	static RestClient mockYes24Client() {
		var builder = RestClient.builder().baseUrl("https://apis.yes24.com/v1");
		server = MockRestServiceServer.bindTo(builder).build();
		return builder.build();
	}

	@BeforeEach
	void reset() {
		server.reset();
		notifications.deleteAllInBatch();
		settings.deleteAllInBatch();
		observedReleases.deleteAllInBatch();
		collections.deleteAllInBatch();
		favorites.deleteAllInBatch();
		artists.deleteAllInBatch();
	}

	@AfterEach
	void verifyRequests() {
		server.verify();
	}

	@Test
	void collectsAtThreeAndPublishesAtNineWithWishlistAndArtistDeduplication() throws Exception {
		var owner = user("follows-artist");
		var wishlistOnly = user("wishlist-only");
		var unrelated = user("unrelated");
		var artist = artists.save(ArtistEntity.create("밴드", "The Band", "ㅂ"));
		favorites.save(UserFavoriteArtistEntity.create(owner, artist));
		var scheduler = scheduler();

		when(clock.instant()).thenReturn(COLLECT_AT.minus(1, ChronoUnit.DAYS));
		expectFeed("003", OLD_RELEASE);
		expectFeed("003001018");
		scheduler.collect();
		assertThat(notifications.count()).isZero();
		assertThat(observedReleases.count()).isEqualTo(1);
		server.verify();
		server.reset();

		wishlist(owner, YES24_ID_OFFSET + 103);
		wishlist(wishlistOnly, YES24_ID_OFFSET + 104);
		wishlist(wishlistOnly, 104L);
		when(clock.instant()).thenReturn(COLLECT_AT);
		expectCollection();
		expectCollection();
		scheduler.collect();
		scheduler.collect();
		List<NotificationEntity> pending = notifications.findAll();
		assertThat(pending).hasSize(3).allSatisfy(notification -> {
			assertThat(notification.getScheduledAt()).isEqualTo(PUBLISH_AT);
			assertThat(notification.getPublishedAt()).isNull();
		});

		when(clock.instant()).thenReturn(PUBLISH_AT.minusSeconds(1));
		scheduler().publishDue();
		inbox(owner, 0);
		var release = pending.stream().filter(value -> value.getAlbumId() == YES24_ID_OFFSET + 102).findFirst().orElseThrow();
		mvc.perform(put("/api/v1/notifications/{id}/read", release.getId()).with(authenticated(owner)))
				.andExpect(status().isNotFound());

		when(clock.instant()).thenReturn(PUBLISH_AT);
		scheduler().publishDue();
		scheduler().publishDue();
		inbox(owner, 2);
		inbox(wishlistOnly, 1);
		inbox(unrelated, 0);
		mvc.perform(get("/api/v1/notifications").param("type", "ARTIST_NEW_RELEASE").with(authenticated(owner)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(1))
				.andExpect(jsonPath("$.data.items[0].action.targetId").value(Long.toString(YES24_ID_OFFSET + 102)))
				.andExpect(jsonPath("$.data.items[0].createdAt").value(PUBLISH_AT.toString()))
				.andExpect(jsonPath("$.data.unreadCount").value(2));
		mvc.perform(get("/api/v1/notifications/unread-count").with(authenticated(owner)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.unreadCount").value(2));
		mvc.perform(put("/api/v1/notifications/{id}/read", release.getId()).with(authenticated(wishlistOnly)))
				.andExpect(status().isNotFound());
		mvc.perform(put("/api/v1/notifications/{id}/read", release.getId()).with(authenticated(owner)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.readAt").value(PUBLISH_AT.toString()));
		when(clock.instant()).thenReturn(PUBLISH_AT.plusSeconds(30));
		mvc.perform(put("/api/v1/notifications/{id}/read", release.getId()).with(authenticated(owner)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.readAt").value(PUBLISH_AT.toString()));
		mvc.perform(get("/api/v1/notifications").param("read", "UNREAD").with(authenticated(owner)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(1))
				.andExpect(jsonPath("$.data.items[0].type").value("PREORDER_REMINDER"));
		mvc.perform(put("/api/v1/notifications/read-all").with(authenticated(owner)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.updatedCount").value(1));
		mvc.perform(put("/api/v1/notifications/read-all").with(authenticated(owner)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.updatedCount").value(0));
		mvc.perform(get("/api/v1/notifications").param("read", "READ").with(authenticated(owner)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(2))
				.andExpect(jsonPath("$.data.unreadCount").value(0));
		inbox(wishlistOnly, 1);
	}

	@Test
	void keepsPreordersWhenReleaseFeedFailsAndPublishesOverdueItemsAfterOptOut() throws Exception {
		var optedOut = user("opts-out-before-publication");
		var enabled = user("notified-after-restart");
		wishlist(optedOut, YES24_ID_OFFSET + 104);
		wishlist(enabled, YES24_ID_OFFSET + 104);
		when(clock.instant()).thenReturn(COLLECT_AT);
		server.expect(queryParam("categoryId", "003")).andRespond(withServerError());
		expectFeedPage("003001018", 1, 101, MERCHANDISE);
		expectFeedPage("003001018", 2, 101, WISHLIST_RESERVATION);
		scheduler().collect();
		assertThat(notifications.count()).isEqualTo(2);

		mvc.perform(patch("/api/v1/me/notification-settings").with(authenticated(optedOut))
						.contentType(MediaType.APPLICATION_JSON).content("{\"preorderReminderEnabled\":false}"))
				.andExpect(status().isOk());
		Instant recoveredAt = PUBLISH_AT.plusSeconds(300);
		when(clock.instant()).thenReturn(recoveredAt);
		scheduler().publishDue();
		assertThat(notifications.findAll()).singleElement().satisfies(notification -> {
			assertThat(notification.getPublishedAt()).isEqualTo(recoveredAt);
			assertThat(notification.getScheduledAt()).isEqualTo(PUBLISH_AT);
		});
		inbox(optedOut, 0);
		inbox(enabled, 1);
	}

	private void expectCollection() {
		expectFeed("003", NEW_RELEASE, OLD_RELEASE, album(105, "미관심", "판매중"), MERCHANDISE);
		expectFeed("003001018", RESERVATION, album(106, "밴드", "품절"), MERCHANDISE);
		server.expect(queryParam("query", "104")).andExpect(queryParam("searchType", "ItemId"))
				.andRespond(withSuccess(page(WISHLIST_RESERVATION), MediaType.APPLICATION_JSON));
	}

	private void expectFeed(String category, String... albums) {
		expectFeedPage(category, 1, albums.length, albums);
	}

	private void expectFeedPage(String category, int page, int total, String... albums) {
		server.expect(queryParam("categoryId", category)).andExpect(queryParam("page", Integer.toString(page)))
				.andExpect(queryParam("sort", "RegDate")).andExpect(header("X-Api-Key", "test-key"))
				.andRespond(withSuccess(page(total, albums), MediaType.APPLICATION_JSON));
	}

	private static String page(String... albums) {
		return page(albums.length, albums);
	}

	private static String page(int total, String... albums) {
		return "{\"success\":true,\"data\":{\"totalCount\":%d,\"items\":[%s]}}"
				.formatted(total, String.join(",", albums));
	}

	private static String album(long id, String artist, String status) {
		return """
				{"itemId":%d,"title":"Album %d","author":"%s","goodsType":"LP","itemStatus":"%s"}
				""".formatted(id, id, artist, status);
	}

	private void inbox(UserEntity user, int count) throws Exception {
		mvc.perform(get("/api/v1/notifications").with(authenticated(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(count))
				.andExpect(jsonPath("$.data.unreadCount").value(count));
	}

	private void wishlist(UserEntity user, long albumId) {
		collections.save(CollectionItemEntity.create(user, albumId, "Wishlist album", "Artist", null, LP,
				"음반", null, 40000, 39000, WISHLIST, NEW, 0, null, null, null));
	}

	private NotificationScheduler scheduler() {
		return new NotificationScheduler(Optional.of(collector), queue, clock);
	}

	private UserEntity user(String id) {
		return users.save(UserEntity.oauth("google", id, null, id, null));
	}

	private static RequestPostProcessor authenticated(UserEntity user) {
		return jwt().jwt(jwt -> jwt.subject(user.getId().toString()));
	}
}
