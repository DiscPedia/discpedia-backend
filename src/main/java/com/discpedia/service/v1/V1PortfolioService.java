package com.discpedia.service.v1;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.V1PortfolioDtos.GenreDistribution;
import com.discpedia.dto.v1.V1PortfolioDtos.PortfolioReportResponse;
import com.discpedia.dto.v1.V1PortfolioDtos.PortfolioValuePoint;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.PortfolioSnapshotEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.PortfolioSnapshotRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.portfolio.CollectionValuationService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class V1PortfolioService {

	private final CollectionItemRepository collections;
	private final PortfolioSnapshotRepository snapshots;
	private final UserRepository users;
	private final CollectionValuationService valuation;
	private final Clock clock;

	@Transactional(readOnly = true)
	public PortfolioReportResponse report(Long userId, int months) {
		if (months < 1 || months > 24) {
			throw new IllegalArgumentException("months must be between 1 and 24");
		}
		if (!users.existsById(userId)) {
			throw userNotFound();
		}
		Instant now = clock.instant();
		LocalDate today = LocalDate.ofInstant(now, CollectionValuationService.ZONE);
		CurrentValue current = currentValue(userId, today);
		YearMonth previousMonth = YearMonth.from(today).minusMonths(1);
		PortfolioSnapshotEntity previous = snapshots
				.findFirstByUserIdAndSnapshotDateBetweenOrderBySnapshotDateDesc(
						userId, previousMonth.atDay(1), previousMonth.atEndOfMonth())
				.orElse(null);
		Long changeAmount = previous == null ? null : current.totalValue() - previous.getTotalValue();
		Double changeRate = previous == null || previous.getTotalValue() == 0
				? null : percentage(changeAmount, previous.getTotalValue());
		return new PortfolioReportResponse(current.totalValue(), current.ownedCount(), current.fallbackCount(),
				changeAmount, changeRate, previous == null ? null : previous.getSnapshotDate(), now,
				history(userId, today, months, current), current.genres());
	}

	@Transactional
	public UserEntity lockUser(Long userId) {
		return users.findLockedById(userId).orElseThrow(V1PortfolioService::userNotFound);
	}

	@Transactional
	public void recordCurrent(Long userId) {
		UserEntity user = lockUser(userId);
		Instant now = clock.instant();
		LocalDate today = LocalDate.ofInstant(now, CollectionValuationService.ZONE);
		CurrentValue current = currentValue(userId, today);
		PortfolioSnapshotEntity snapshot = snapshots.findByUserIdAndSnapshotDate(userId, today)
				.orElseGet(() -> PortfolioSnapshotEntity.create(user, today,
						current.totalValue(), current.ownedCount(), current.fallbackCount(), now));
		snapshot.updateValue(current.totalValue(), current.ownedCount(), current.fallbackCount(), now);
		snapshots.save(snapshot);
	}

	private CurrentValue currentValue(Long userId, LocalDate date) {
		List<CollectionItemEntity> items = collections.findByUserIdAndStatus(userId, CollectionStatus.OWNED);
		Map<Long, Integer> prices = valuation.prices(items, date);
		long total = items.stream().mapToLong(item -> valuation.price(item, prices)).sum();
		int fallbackCount = (int) items.stream().filter(item -> valuation.usesFallback(item, prices)).count();
		Map<MusicGenre, Integer> genreCounts = new EnumMap<>(MusicGenre.class);
		items.forEach(item -> genreCounts.merge(item.resolvedGenre(), 1, Integer::sum));
		List<GenreDistribution> genres = genreCounts.entrySet().stream()
				.map(entry -> new GenreDistribution(entry.getKey(), entry.getValue(), percentage(entry.getValue(), items.size())))
				.toList();
		return new CurrentValue(total, items.size(), fallbackCount, genres);
	}

	private List<PortfolioValuePoint> history(Long userId, LocalDate today, int months, CurrentValue current) {
		LocalDate start = YearMonth.from(today).minusMonths(months - 1).atDay(1);
		Map<YearMonth, PortfolioValuePoint> points = new TreeMap<>();
		for (PortfolioSnapshotEntity snapshot : snapshots.findByUserIdAndSnapshotDateBetweenOrderBySnapshotDateAsc(
				userId, start, today)) {
			YearMonth month = YearMonth.from(snapshot.getSnapshotDate());
			points.put(month, new PortfolioValuePoint(month.toString(), snapshot.getSnapshotDate(),
					snapshot.getTotalValue(), snapshot.getOwnedCount(), snapshot.getFallbackCount()));
		}
		if (current.ownedCount() > 0 || !points.isEmpty()) {
			YearMonth month = YearMonth.from(today);
			points.put(month, new PortfolioValuePoint(month.toString(), today,
					current.totalValue(), current.ownedCount(), current.fallbackCount()));
		}
		return List.copyOf(points.values());
	}

	private static double percentage(long amount, long baseline) {
		return BigDecimal.valueOf(amount).multiply(BigDecimal.valueOf(100))
				.divide(BigDecimal.valueOf(baseline), 2, RoundingMode.HALF_UP).doubleValue();
	}

	private static V1ApiException userNotFound() {
		return new V1ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found");
	}

	private record CurrentValue(long totalValue, int ownedCount, int fallbackCount, List<GenreDistribution> genres) {
	}
}
