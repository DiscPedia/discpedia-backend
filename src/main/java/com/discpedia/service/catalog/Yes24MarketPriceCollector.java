package com.discpedia.service.catalog;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.repository.PriceAlertRepository;
import com.discpedia.service.notification.PriceAlertEvaluator;
import com.discpedia.service.portfolio.CollectionValuationService;
import com.discpedia.service.portfolio.MarketPriceSnapshotStore;
import java.time.Clock;
import java.time.LocalDate;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "yes24", matchIfMissing = true)
@ConditionalOnProperty(name = "app.market-prices.scheduling-enabled", havingValue = "true")
class Yes24MarketPriceCollector {

	private static final Logger log = LoggerFactory.getLogger(Yes24MarketPriceCollector.class);

	private final Yes24UsedPriceClient client;
	private final CollectionItemRepository collections;
	private final PriceAlertRepository alerts;
	private final MarketPriceSnapshotRepository snapshots;
	private final MarketPriceSnapshotStore store;
	private final PriceAlertEvaluator evaluator;
	private final Clock clock;
	private final Environment environment;

	@EventListener(ApplicationReadyEvent.class)
	void collectOnStartup() {
		if (environment.getProperty("app.market-prices.run-on-startup", Boolean.class, false)) {
			collect();
		}
	}

	@Scheduled(cron = "${app.market-prices.cron:0 10 3 * * *}", zone = "Asia/Seoul")
	void collect() {
		var ids = new TreeSet<>(collections.findAlbumIdsByStatus(CollectionStatus.OWNED));
		ids.addAll(collections.findAlbumIdsByStatus(CollectionStatus.WISHLIST));
		ids.addAll(alerts.findActiveAlbumIds());
		int saved = 0;
		int skipped = 0;
		int failed = 0;
		for (long id : ids) {
			if (!CatalogAlbumId.isYes24(id)) {
				continue;
			}
			try {
				if (collect(id)) {
					saved++;
				}
				else {
					skipped++;
				}
			}
			catch (RuntimeException ex) {
				failed++;
				log.warn("yes24_market_price_failed albumId={} error={}", id, ex.getClass().getSimpleName());
			}
		}
		log.info("yes24_market_price_collection_completed saved={} skipped={} failed={}", saved, skipped, failed);
	}

	private boolean collect(long albumId) {
		var today = LocalDate.ofInstant(clock.instant(), CollectionValuationService.ZONE);
		if (snapshots.existsByAladinItemIdAndSnapshotDate(albumId, today)) {
			evaluator.evaluate(albumId, today);
			return false;
		}
		var quote = client.find(albumId);
		if (quote.isEmpty()) {
			return false;
		}
		var fetchedAt = clock.instant();
		var date = LocalDate.ofInstant(fetchedAt, CollectionValuationService.ZONE);
		var price = quote.orElseThrow();
		boolean stored;
		try {
			stored = store.store(MarketPriceSnapshotEntity.create(
					albumId, date, price.price(), price.listingCount(), fetchedAt));
		}
		catch (DataIntegrityViolationException ex) {
			if (!snapshots.existsByAladinItemIdAndSnapshotDate(albumId, date)) {
				throw ex;
			}
			stored = false;
		}
		evaluator.evaluate(albumId, date);
		return stored;
	}
}
