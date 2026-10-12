package com.discpedia.service.portfolio;

import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CollectionValuationService {

	public static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

	private final MarketPriceSnapshotRepository repository;
	private final Clock clock;

	@Transactional(readOnly = true)
	public Map<Long, Integer> prices(List<CollectionItemEntity> items) {
		return prices(items, LocalDate.ofInstant(clock.instant(), ZONE));
	}

	@Transactional(readOnly = true)
	public Map<Long, Integer> prices(List<CollectionItemEntity> items, LocalDate date) {
		if (items.isEmpty()) {
			return Map.of();
		}
		List<Long> albumIds = items.stream().map(CollectionItemEntity::getAladinItemId).distinct().toList();
		return repository.findLatestValidPrices(albumIds, date).stream().collect(Collectors.toMap(
				MarketPriceSnapshotEntity::getAladinItemId, MarketPriceSnapshotEntity::getRepresentativePrice));
	}

	public int price(CollectionItemEntity item, Map<Long, Integer> prices) {
		return prices.getOrDefault(item.getAladinItemId(), item.getCurrentEstimatedPrice());
	}

	public boolean usesFallback(CollectionItemEntity item, Map<Long, Integer> prices) {
		return !prices.containsKey(item.getAladinItemId());
	}
}
