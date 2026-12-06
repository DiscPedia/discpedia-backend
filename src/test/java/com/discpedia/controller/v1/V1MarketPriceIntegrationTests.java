package com.discpedia.controller.v1;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.P2ApiEnums.PriceAlertCondition;
import com.discpedia.dto.v1.P2ApiEnums.PriceAlertRepeatPolicy;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.entity.NotificationSettingsEntity;
import com.discpedia.entity.PriceAlertEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.PriceAlertRepository;
import com.discpedia.repository.NotificationSettingsRepository;
import com.discpedia.service.notification.PriceAlertEvaluator;
import com.discpedia.repository.UserRepository;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.service.catalog.CatalogAlbum;
import com.discpedia.service.catalog.CatalogClient;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class V1MarketPriceIntegrationTests {

	private static final long ALBUM_ID = 1_000_000_000_524L;
	private static final Instant NOW = Instant.parse("2026-11-23T18:10:00Z");
	private static final LocalDate TODAY = LocalDate.of(2026, 11, 24);

	@Autowired
	private MockMvc mvc;
	@Autowired
	private MarketPriceSnapshotRepository prices;
	@Autowired
	private UserRepository users;
	@Autowired
	private PriceAlertRepository alerts;
	@Autowired
	private NotificationSettingsRepository settings;
	@Autowired
	private PriceAlertEvaluator evaluator;
	@MockitoBean
	private CatalogClient catalog;
	@MockitoBean
	private Clock clock;

	@BeforeEach
	void setUp() {
		when(clock.instant()).thenReturn(NOW);
		when(catalog.findAlbum(ALBUM_ID)).thenReturn(Optional.of(new CatalogAlbum(
				ALBUM_ID, "Test LP", "Test artist", MediaType.LP, null, null, null, null, null, null,
				30_000, 35_000, null, null, null, "MUSIC", null, 0, 0, null, null, 0, null)));
	}

	@Test
	void returnsWeeklyHistoryAndUsesOnlyValidPricesForChange() throws Exception {
		prices.save(MarketPriceSnapshotEntity.create(ALBUM_ID, TODAY.minusDays(7), 25_000, 1, NOW));
		prices.save(MarketPriceSnapshotEntity.create(ALBUM_ID, TODAY.minusDays(6), 40_000, 2, NOW));
		prices.save(MarketPriceSnapshotEntity.create(ALBUM_ID, TODAY.minusDays(1), 32_000, 1, NOW));
		prices.save(MarketPriceSnapshotEntity.create(ALBUM_ID, TODAY, null, 0, NOW));
		prices.save(MarketPriceSnapshotEntity.create(ALBUM_ID, TODAY.plusDays(1), 90_000, 1, NOW));

		mvc.perform(get("/api/v1/albums/{id}/market-prices", ALBUM_ID).with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.points.length()").value(3))
				.andExpect(jsonPath("$.data.points[2].listingCount").value(0))
				.andExpect(jsonPath("$.data.summary.currentPrice").value(32_000))
				.andExpect(jsonPath("$.data.summary.lowestPrice").value(32_000))
				.andExpect(jsonPath("$.data.summary.highestPrice").value(40_000))
				.andExpect(jsonPath("$.data.summary.changeRate").value(-20.0));
	}

	@Test
	void returnsEmptyHistoryAndRejectsAnUnknownAlbum() throws Exception {
		mvc.perform(get("/api/v1/albums/{id}/market-prices", ALBUM_ID).param("period", "ALL").with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.points").isEmpty())
				.andExpect(jsonPath("$.data.summary.currentPrice").doesNotExist());

		mvc.perform(get("/api/v1/albums/3/market-prices").with(jwt()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.data.errorCode").value("ALBUM_NOT_FOUND"));
	}

	@Test
	void listsOnlyTheCallersAlertsInUpdatedOrderAndFiltersByActive() throws Exception {
		var owner = users.save(UserEntity.oauth("google", "alert-owner", "alert-owner@example.com", "Owner", null));
		var other = users.save(UserEntity.oauth("google", "alert-other", "alert-other@example.com", "Other", null));
		var active = alerts.save(alert(owner, true, NOW.minusSeconds(60)));
		var inactive = alerts.save(alert(owner, false, NOW));
		alerts.save(alert(other, true, NOW));

		var authenticated = jwt().jwt(token -> token.subject(owner.getId().toString()));
		mvc.perform(get("/api/v1/me/price-alerts").with(authenticated))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(2))
				.andExpect(jsonPath("$.data.items[0].priceAlertId").value(inactive.getId()));
		mvc.perform(get("/api/v1/me/price-alerts").param("active", "true").with(authenticated))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(1))
				.andExpect(jsonPath("$.data.items[0].priceAlertId").value(active.getId()))
				.andExpect(jsonPath("$.data.items[0].album.aladinItemId").value(ALBUM_ID));
	}

	@Test
	void createsAnAlertWithoutACollectionAndRejectsIncompatibleThresholds() throws Exception {
		var owner = users.save(UserEntity.oauth("google", "alert-create", "alert-create@example.com", "Owner", null));
		var authenticated = jwt().jwt(token -> token.subject(owner.getId().toString()));
		var endpoint = "/api/v1/albums/{id}/price-alerts";
		var json = org.springframework.http.MediaType.APPLICATION_JSON;

		mvc.perform(post(endpoint, ALBUM_ID).with(authenticated).contentType(json).content("""
				{"condition":"AT_OR_BELOW","targetPrice":35000,"repeatPolicy":"ONCE","active":true}
				""")).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.album.aladinItemId").value(ALBUM_ID))
				.andExpect(jsonPath("$.data.targetPrice").value(35_000));
		mvc.perform(post(endpoint, ALBUM_ID).with(authenticated).contentType(json).content("""
				{"condition":"CHANGE_RATE_DOWN","targetPrice":35000,"changeRateThreshold":10,"repeatPolicy":"ONCE","active":true}
				""")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.data.errorCode").value("INVALID_PRICE_ALERT_CONDITION"));
	}

	@Test
	void patchesOnlySentFieldsAndEnforcesOwnership() throws Exception {
		var owner = users.save(UserEntity.oauth("google", "patch-owner", "patch-owner@example.com", "Owner", null));
		var other = users.save(UserEntity.oauth("google", "patch-other", "patch-other@example.com", "Other", null));
		var id = alerts.save(alert(owner, true, NOW)).getId();
		var endpoint = "/api/v1/price-alerts/{id}";
		var json = org.springframework.http.MediaType.APPLICATION_JSON;
		var authenticated = jwt().jwt(token -> token.subject(owner.getId().toString()));

		mvc.perform(patch(endpoint, id).with(authenticated).contentType(json).content("""
				{"active":false}
				""")).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.active").value(false))
				.andExpect(jsonPath("$.data.targetPrice").value(35_000));
		mvc.perform(patch(endpoint, id).with(authenticated).contentType(json).content("""
				{"condition":"CHANGE_RATE_DOWN","targetPrice":null,"changeRateThreshold":10}
				""")).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.targetPrice").doesNotExist())
				.andExpect(jsonPath("$.data.changeRateThreshold").value(10));
		mvc.perform(patch(endpoint, id).with(authenticated).contentType(json).content("""
				{"changeRateThreshold":null}
				""")).andExpect(status().isBadRequest());
		mvc.perform(patch(endpoint, id).with(jwt().jwt(token -> token.subject(other.getId().toString())))
				.contentType(json).content("{}")).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.data.errorCode").value("RESOURCE_ACCESS_DENIED"));
	}

	@Test
	void deletesOnlyTheCallersAlerts() throws Exception {
		var owner = users.save(UserEntity.oauth("google", "delete-owner", "delete-owner@example.com", "Owner", null));
		var other = users.save(UserEntity.oauth("google", "delete-other", "delete-other@example.com", "Other", null));
		long id = alerts.save(alert(owner, true, NOW)).getId();
		var endpoint = "/api/v1/price-alerts/{id}";
		var authenticated = jwt().jwt(token -> token.subject(owner.getId().toString()));

		mvc.perform(delete(endpoint, id).with(jwt().jwt(token -> token.subject(other.getId().toString()))))
				.andExpect(status().isForbidden());
		mvc.perform(delete(endpoint, id).with(authenticated))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").doesNotExist());
		mvc.perform(delete(endpoint, id).with(authenticated))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.data.errorCode").value("PRICE_ALERT_NOT_FOUND"));
	}

	@Test
	void ranksOnlyTwoValidObservationsAndPaginatesStableTies() throws Exception {
		var owner = users.save(UserEntity.oauth("google", "movers-owner", "movers-owner@example.com", "Owner", null));
		for (long id = ALBUM_ID; id < ALBUM_ID + 4; id++) {
			alerts.save(PriceAlertEntity.create(owner, id, "Ranked LP", "Test artist", null, MediaType.LP,
					MusicGenre.JAZZ, PriceAlertCondition.AT_OR_BELOW, 35_000, null,
					PriceAlertRepeatPolicy.ONCE, true, NOW));
			prices.save(MarketPriceSnapshotEntity.create(id, TODAY.minusDays(1), 20_000, 1, NOW));
		}
		prices.save(MarketPriceSnapshotEntity.create(ALBUM_ID, TODAY, 24_000, 1, NOW));
		prices.save(MarketPriceSnapshotEntity.create(ALBUM_ID + 1, TODAY, 24_000, 1, NOW));
		prices.save(MarketPriceSnapshotEntity.create(ALBUM_ID + 2, TODAY, 18_000, 1, NOW));
		prices.save(MarketPriceSnapshotEntity.create(ALBUM_ID + 3, TODAY, null, 0, NOW));

		mvc.perform(get("/api/v1/market/movers").param("size", "1").param("genre", "JAZZ").with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(2))
				.andExpect(jsonPath("$.data.items[0].album.aladinItemId").value(ALBUM_ID))
				.andExpect(jsonPath("$.data.items[0].changeRate").value(20.0));
		mvc.perform(get("/api/v1/market/movers").param("direction", "FALL").with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(1))
				.andExpect(jsonPath("$.data.items[0].album.aladinItemId").value(ALBUM_ID + 2));
	}

	@Test
	void evaluatesRepeatAlertsOnlyAfterAValidPriceLeavesAndReentersTheCondition() throws Exception {
		var owner = users.save(UserEntity.oauth("google", "repeat-owner", "repeat-owner@example.com", "Owner", null));
		var preferences = NotificationSettingsEntity.defaults(owner);
		preferences.update(null, null, null, null, true, null, NOW.minusSeconds(86_400));
		settings.save(preferences);
		alerts.save(PriceAlertEntity.create(owner, ALBUM_ID, "Test LP", "Test artist", null, MediaType.LP,
				MusicGenre.JAZZ, PriceAlertCondition.AT_OR_BELOW, 35_000, null,
				PriceAlertRepeatPolicy.REPEAT, true, NOW.minusSeconds(86_400 * 7)));

		observe(TODAY.minusDays(4), 34_000, 1);
		evaluator.evaluate(ALBUM_ID, TODAY.minusDays(4));
		observe(TODAY.minusDays(3), null, 0);
		observe(TODAY.minusDays(2), 33_000, 1);
		observe(TODAY.minusDays(1), 36_000, 1);
		observe(TODAY, 35_000, 1);

		mvc.perform(get("/api/v1/notifications").param("type", "PRICE_TARGET_REACHED")
						.with(jwt().jwt(token -> token.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(2));
	}

	@Test
	void deactivatesAOnceAlertAfterPublishingAndKeepsAlertsOptIn() throws Exception {
		var owner = users.save(UserEntity.oauth("google", "once-owner", "once-owner@example.com", "Owner", null));
		var other = users.save(UserEntity.oauth("google", "opt-out", "opt-out@example.com", "Opt out", null));
		var preferences = NotificationSettingsEntity.defaults(owner);
		preferences.update(null, null, null, null, true, null, NOW.minusSeconds(86_400));
		settings.save(preferences);
		var once = alerts.save(alert(owner, true, NOW.minusSeconds(86_400 * 3)));
		var optedOut = alerts.save(alert(other, true, NOW.minusSeconds(86_400 * 3)));

		observe(TODAY.minusDays(1), 34_000, 1);
		observe(TODAY, 30_000, 1);

		org.assertj.core.api.Assertions.assertThat(once.isActive()).isFalse();
		org.assertj.core.api.Assertions.assertThat(once.getLastTriggeredAt()).isEqualTo(NOW);
		org.assertj.core.api.Assertions.assertThat(optedOut.isActive()).isTrue();
		mvc.perform(get("/api/v1/notifications").param("type", "PRICE_TARGET_REACHED")
						.with(jwt().jwt(token -> token.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(1));
	}

	private void observe(LocalDate date, Integer price, int count) {
		prices.save(MarketPriceSnapshotEntity.create(ALBUM_ID, date, price, count,
				NOW.minusSeconds(86_400 * java.time.temporal.ChronoUnit.DAYS.between(date, TODAY))));
		evaluator.evaluate(ALBUM_ID, date);
	}

	private static PriceAlertEntity alert(UserEntity owner, boolean active, Instant now) {
		return PriceAlertEntity.create(owner, ALBUM_ID, "Test LP", "Test artist", null, MediaType.LP, MusicGenre.JAZZ,
				PriceAlertCondition.AT_OR_BELOW, 35_000, null, PriceAlertRepeatPolicy.ONCE, active, now);
	}
}
