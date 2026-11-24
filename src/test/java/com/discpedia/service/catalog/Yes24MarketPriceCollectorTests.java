package com.discpedia.service.catalog;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.repository.PriceAlertRepository;
import com.discpedia.service.notification.PriceAlertEvaluator;
import com.discpedia.service.portfolio.MarketPriceSnapshotStore;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;

class Yes24MarketPriceCollectorTests {

	@Test
	void runsAtStartupOnlyWhenExplicitlyEnabled() {
		var environment = mock(Environment.class);
		var collections = mock(CollectionItemRepository.class);
		var collector = new Yes24MarketPriceCollector(mock(Yes24UsedPriceClient.class), collections,
				mock(PriceAlertRepository.class), mock(MarketPriceSnapshotRepository.class),
				mock(MarketPriceSnapshotStore.class), mock(PriceAlertEvaluator.class), Clock.systemUTC(), environment);
		when(environment.getProperty("app.market-prices.run-on-startup", Boolean.class, false))
				.thenReturn(false, true);

		collector.collectOnStartup();
		verify(collections, never()).findAlbumIdsByStatus(CollectionStatus.OWNED);
		collector.collectOnStartup();
		verify(collections).findAlbumIdsByStatus(CollectionStatus.OWNED);
	}

	@Test
	void collectsDistinctYes24AlbumsAndSkipsPreviouslyRecordedAndUnknownPrices() {
		var client = mock(Yes24UsedPriceClient.class);
		var collections = mock(CollectionItemRepository.class);
		var alerts = mock(PriceAlertRepository.class);
		var snapshots = mock(MarketPriceSnapshotRepository.class);
		var store = mock(MarketPriceSnapshotStore.class);
		var evaluator = mock(PriceAlertEvaluator.class);
		var clock = Clock.fixed(Instant.parse("2026-11-23T18:10:00Z"), ZoneOffset.UTC);
		var collector = new Yes24MarketPriceCollector(client, collections, alerts, snapshots, store, evaluator, clock, mock(Environment.class));
		var today = LocalDate.of(2026, 11, 24);
		long observed = CatalogAlbumId.fromYes24(10);
		long existing = CatalogAlbumId.fromYes24(11);
		long unknown = CatalogAlbumId.fromYes24(12);
		when(collections.findAlbumIdsByStatus(CollectionStatus.OWNED)).thenReturn(List.of(100L, observed, existing));
		when(collections.findAlbumIdsByStatus(CollectionStatus.WISHLIST)).thenReturn(List.of(observed, unknown));
		when(snapshots.existsByAladinItemIdAndSnapshotDate(existing, today)).thenReturn(true);
		when(client.find(observed)).thenReturn(Optional.of(new Yes24UsedPriceClient.Quote(32_000, 2)));
		when(alerts.findActiveAlbumIds()).thenReturn(List.of(observed, unknown));
		when(client.find(unknown)).thenReturn(Optional.empty());
		when(store.store(org.mockito.ArgumentMatchers.any())).thenReturn(true);

		collector.collect();

		verify(client).find(observed);
		verify(evaluator).evaluate(observed, today);
		verify(evaluator).evaluate(existing, today);
		verify(client, never()).find(existing);
		verify(client, never()).find(100L);
		verify(store).store(argThat(snapshot -> snapshot.getAladinItemId() == observed
				&& snapshot.getSnapshotDate().equals(today)
				&& snapshot.getRepresentativePrice() == 32_000
				&& snapshot.getListingCount() == 2));
	}
}
