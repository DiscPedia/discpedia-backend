package com.discpedia.service.portfolio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.discpedia.dto.aladin.AladinUsedMusicItem;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.repository.PortfolioSnapshotRepository;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import com.discpedia.service.v1.V1PortfolioService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class MarketPriceCollectionServiceTests {

	@Mock
	private CollectionItemRepository collections;
	@Mock
	private MarketPriceSnapshotRepository prices;
	@Mock
	private PortfolioSnapshotRepository snapshots;
	@Mock
	private AladinUsedMusicClient client;
	@Mock
	private MarketPriceSnapshotStore store;
	@Mock
	private V1PortfolioService portfolio;

	private final Clock clock = Clock.fixed(Instant.parse("2026-10-11T15:30:00Z"), ZoneOffset.UTC);
	private final LocalDate date = LocalDate.of(2026, 10, 12);

	@Test
	void skipsAlreadyCollectedAlbumsAndContinuesAfterFailureThenRecordsTrackedUsers() throws Exception {
		when(collections.findAlbumIdsByStatus(CollectionStatus.OWNED)).thenReturn(List.of(1L, 2L, 3L));
		when(prices.existsByAladinItemIdAndSnapshotDate(1L, date)).thenReturn(true);
		when(client.fetchUsedMusicDetail(2L)).thenThrow(new IllegalStateException("provider unavailable"));
		when(client.fetchUsedMusicDetail(3L)).thenReturn(response(3L, "{\"itemCount\":2,\"minPrice\":30000}"));
		when(store.store(any())).thenReturn(true);
		when(collections.findUserIdsByStatus(CollectionStatus.OWNED)).thenReturn(List.of(10L));
		when(snapshots.findTrackedUserIds()).thenReturn(List.of(10L, 11L));

		var result = service().collectDailyPrices();

		assertThat(result.savedCount()).isEqualTo(1);
		assertThat(result.skippedCount()).isEqualTo(1);
		assertThat(result.failedCount()).isEqualTo(1);
		verify(store).store(org.mockito.ArgumentMatchers.argThat(s -> s.getRepresentativePrice() == 30000
				&& s.getListingCount() == 2 && s.getSnapshotDate().equals(date)));
		verify(portfolio).recordCurrent(10L);
		verify(portfolio).recordCurrent(11L);
	}

	@Test
	void storesNullForNoListingsButDoesNotSaveInvalidOrMismatchedPrices() throws Exception {
		when(collections.findAlbumIdsByStatus(CollectionStatus.OWNED)).thenReturn(List.of(1L, 2L, 3L, 4L));
		when(client.fetchUsedMusicDetail(1L)).thenReturn(response(1L, "{\"itemCount\":0,\"minPrice\":0}"));
		when(client.fetchUsedMusicDetail(2L)).thenReturn(response(2L, "{\"itemCount\":1,\"minPrice\":-1}"));
		when(client.fetchUsedMusicDetail(3L)).thenReturn(response(99L, "{\"itemCount\":1,\"minPrice\":30000}"));
		when(client.fetchUsedMusicDetail(4L)).thenReturn(new AladinUsedMusicResponse(null, null, null, List.of()));
		when(store.store(any())).thenReturn(true);

		var result = service().collectDailyPrices();

		assertThat(result.savedCount()).isEqualTo(1);
		assertThat(result.failedCount()).isEqualTo(3);
		verify(store).store(org.mockito.ArgumentMatchers.argThat(s -> s.getAladinItemId() == 1L
				&& s.getRepresentativePrice() == null && s.getListingCount() == 0));
	}

	@Test
	void treatsConcurrentSaveAsSkipAndContinuesRecordingAfterUserFailure() throws Exception {
		when(collections.findAlbumIdsByStatus(CollectionStatus.OWNED)).thenReturn(List.of(1L));
		when(client.fetchUsedMusicDetail(1L)).thenReturn(response(1L, "{\"itemCount\":1,\"minPrice\":30000}"));
		when(store.store(any())).thenReturn(false);
		when(collections.findUserIdsByStatus(CollectionStatus.OWNED)).thenReturn(List.of(10L, 11L));
		doThrow(new IllegalStateException("retry later")).when(portfolio).recordCurrent(10L);

		var result = service().collectDailyPrices();

		assertThat(result.skippedCount()).isEqualTo(1);
		assertThat(result.failedUserCount()).isEqualTo(1);
		assertThat(result.recordedUserCount()).isEqualTo(1);
		verify(portfolio).recordCurrent(11L);
	}

	@Test
	void treatsMissingUsedListAsNoListingsAndMalformedCountAsFailure() throws Exception {
		when(collections.findAlbumIdsByStatus(CollectionStatus.OWNED)).thenReturn(List.of(1L, 2L));
		var missing = new ObjectMapper().readValue("{\"item\":[{\"itemId\":1}]}", AladinUsedMusicResponse.class);
		when(client.fetchUsedMusicDetail(1L)).thenReturn(missing);
		when(client.fetchUsedMusicDetail(2L)).thenReturn(response(2L, "{\"itemCount\":\"invalid\",\"minPrice\":30000}"));
		when(store.store(any())).thenReturn(true);

		var result = service().collectDailyPrices();

		assertThat(result.savedCount()).isEqualTo(1);
		assertThat(result.failedCount()).isEqualTo(1);
	}

	@Test
	void handlesUniqueConstraintRaceAfterAnotherCollectorSavesTheSample() throws Exception {
		when(collections.findAlbumIdsByStatus(CollectionStatus.OWNED)).thenReturn(List.of(1L));
		when(prices.existsByAladinItemIdAndSnapshotDate(1L, date)).thenReturn(false, true);
		when(client.fetchUsedMusicDetail(1L)).thenReturn(response(1L, "{\"itemCount\":1,\"minPrice\":30000}"));
		when(store.store(any())).thenThrow(new DataIntegrityViolationException("duplicate date"));

		var result = service().collectDailyPrices();

		assertThat(result.skippedCount()).isEqualTo(1);
		assertThat(result.failedCount()).isZero();
	}

	@Test
	void assignsSnapshotDateAtFetchCompletionWhenRequestCrossesKoreanMidnight() throws Exception {
		Clock movingClock = mock(Clock.class);
		when(movingClock.instant()).thenReturn(Instant.parse("2026-10-11T14:59:59Z"), Instant.parse("2026-10-11T15:00:01Z"));
		when(collections.findAlbumIdsByStatus(CollectionStatus.OWNED)).thenReturn(List.of(1L));
		when(client.fetchUsedMusicDetail(1L)).thenReturn(response(1L, "{\"itemCount\":1,\"minPrice\":30000}"));
		when(store.store(any())).thenReturn(true);

		new MarketPriceCollectionService(collections, prices, snapshots, client, store, portfolio, movingClock).collectDailyPrices();

		verify(store).store(org.mockito.ArgumentMatchers.argThat(s -> s.getSnapshotDate().equals(date)));
	}

	private MarketPriceCollectionService service() {
		return new MarketPriceCollectionService(collections, prices, snapshots, client, store, portfolio, clock);
	}

	private static AladinUsedMusicResponse response(Long id, String userUsed) throws Exception {
		var subInfo = new ObjectMapper().readTree("{\"usedList\":{\"userUsed\":" + userUsed + "}}");
		return new AladinUsedMusicResponse(null, null, null, List.of(new AladinUsedMusicItem(
				"Album", null, "Artist", null, null, null, null, id,
				30000, 50000, "MUSIC", null, null, null, null, null, null, null, null, null, subInfo)));
	}
}
