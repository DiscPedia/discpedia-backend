package com.discpedia.service.portfolio;

import com.discpedia.dto.aladin.AladinUsedMusicItem;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.repository.PortfolioSnapshotRepository;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import com.discpedia.service.v1.V1PortfolioService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

@Service
@RequiredArgsConstructor
public class MarketPriceCollectionService {

	private static final Logger log = LoggerFactory.getLogger(MarketPriceCollectionService.class);

	private final CollectionItemRepository collections;
	private final MarketPriceSnapshotRepository prices;
	private final PortfolioSnapshotRepository snapshots;
	private final AladinUsedMusicClient client;
	private final MarketPriceSnapshotStore store;
	private final V1PortfolioService portfolio;
	private final Clock clock;

	public CollectionResult collectDailyPrices() {
		int saved = 0;
		int skipped = 0;
		int failed = 0;
		List<Long> albumIds = client.isUnavailable()
				? List.of()
				: collections.findAlbumIdsByStatus(CollectionStatus.OWNED);
		for (Long albumId : albumIds) {
			try {
				if (collectAlbum(albumId)) {
					saved++;
				}
				else {
					skipped++;
				}
			}
			catch (RuntimeException ex) {
				failed++;
				log.warn("portfolio_price_collection_failed albumId={} error={}", albumId, ex.getClass().getSimpleName());
			}
		}
		Set<Long> userIds = new TreeSet<>(collections.findUserIdsByStatus(CollectionStatus.OWNED));
		userIds.addAll(snapshots.findTrackedUserIds());
		int recordedUsers = 0;
		int failedUsers = 0;
		for (Long userId : userIds) {
			try {
				portfolio.recordCurrent(userId);
				recordedUsers++;
			}
			catch (RuntimeException ex) {
				failedUsers++;
				log.warn("portfolio_snapshot_failed userId={} error={}", userId, ex.getClass().getSimpleName());
			}
		}
		return new CollectionResult(saved, skipped, failed, recordedUsers, failedUsers);
	}

	private boolean collectAlbum(Long albumId) {
		LocalDate date = LocalDate.ofInstant(clock.instant(), CollectionValuationService.ZONE);
		if (prices.existsByAladinItemIdAndSnapshotDate(albumId, date)) {
			return false;
		}
		AladinUsedMusicResponse response = client.fetchUsedMusicDetail(albumId);
		if (response == null || response.items().isEmpty()) {
			throw new IllegalArgumentException("Missing Aladin product");
		}
		AladinUsedMusicItem item = response.items().get(0);
		if (!albumId.equals(item.itemId())) {
			throw new IllegalArgumentException("Aladin item ID mismatch");
		}
		PriceSample sample = parsePrice(item.subInfo());
		Instant fetchedAt = clock.instant();
		LocalDate fetchedDate = LocalDate.ofInstant(fetchedAt, CollectionValuationService.ZONE);
		try {
			return store.store(MarketPriceSnapshotEntity.create(albumId, fetchedDate,
					sample.price(), sample.listingCount(), fetchedAt));
		}
		catch (DataIntegrityViolationException ex) {
			// Another scheduler may have committed the same album/date while the HTTP request was in flight.
			if (prices.existsByAladinItemIdAndSnapshotDate(albumId, fetchedDate)) {
				return false;
			}
			throw ex;
		}
	}

	private static PriceSample parsePrice(JsonNode subInfo) {
		if (subInfo != null && !subInfo.isNull() && !subInfo.isObject()) {
			throw new IllegalArgumentException("Invalid Aladin subInfo");
		}
		JsonNode usedList = subInfo == null ? null : subInfo.path("usedList");
		if (usedList != null && !usedList.isMissingNode() && !usedList.isNull() && !usedList.isObject()) {
			throw new IllegalArgumentException("Invalid Aladin usedList");
		}
		JsonNode used = subInfo == null ? null : subInfo.path("usedList").path("userUsed");
		if (used == null || used.isMissingNode() || used.isNull()) {
			return new PriceSample(null, 0);
		}
		JsonNode count = used.path("itemCount");
		if (!count.isIntegralNumber() || !count.canConvertToInt() || count.asInt() < 0) {
			throw new IllegalArgumentException("Invalid Aladin listing count");
		}
		if (count.asInt() == 0) {
			return new PriceSample(null, 0);
		}
		JsonNode price = used.path("minPrice");
		if (!price.isIntegralNumber() || !price.canConvertToInt() || price.asInt() <= 0) {
			throw new IllegalArgumentException("Invalid Aladin used price");
		}
		return new PriceSample(price.asInt(), count.asInt());
	}

	public record CollectionResult(int savedCount, int skippedCount, int failedCount,
			int recordedUserCount, int failedUserCount) {
	}

	private record PriceSample(Integer price, int listingCount) {
	}
}
