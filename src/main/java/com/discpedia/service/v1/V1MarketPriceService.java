package com.discpedia.service.v1;

import com.discpedia.dto.v1.P2ApiEnums.MarketPeriod;
import com.discpedia.dto.v1.V1P2MarketDtos.MarketAlbumSnapshotResponse;
import com.discpedia.dto.v1.V1P2MarketDtos.MarketPriceHistoryResponse;
import com.discpedia.dto.v1.V1P2MarketDtos.MarketPricePointResponse;
import com.discpedia.dto.v1.V1P2MarketDtos.MarketPriceSummaryResponse;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.service.portfolio.CollectionValuationService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class V1MarketPriceService {

	private final V1AlbumService albums;
	private final MarketPriceSnapshotRepository prices;
	private final Clock clock;

	public MarketPriceHistoryResponse history(long albumId, MarketPeriod period) {
		var album = albums.requireAlbum(albumId);
		var today = LocalDate.ofInstant(clock.instant(), CollectionValuationService.ZONE);
		var firstDate = switch (period) {
			case WEEK -> today.minusDays(6);
			case MONTH -> today.minusDays(29);
			case ALL -> LocalDate.of(1000, 1, 1);
		};
		var snapshots = prices.findByAladinItemIdAndSnapshotDateBetweenOrderBySnapshotDateAsc(albumId, firstDate, today);
		var points = snapshots.stream()
				.map(value -> new MarketPricePointResponse(
						value.getSnapshotDate(), value.getRepresentativePrice(), value.getListingCount()))
				.toList();
		return new MarketPriceHistoryResponse(
				new MarketAlbumSnapshotResponse(album.id(), album.title(), album.artist(), album.coverUrl()),
				period, "KRW", summarize(snapshots), points);
	}

	private static MarketPriceSummaryResponse summarize(List<MarketPriceSnapshotEntity> snapshots) {
		var valid = snapshots.stream().filter(value -> value.getRepresentativePrice() != null).toList();
		if (valid.isEmpty()) {
			return new MarketPriceSummaryResponse(null, null, null, null, null, null, null);
		}
		var first = valid.get(0);
		var last = valid.get(valid.size() - 1);
		int firstPrice = first.getRepresentativePrice();
		int lastPrice = last.getRepresentativePrice();
		var stats = valid.stream().mapToInt(MarketPriceSnapshotEntity::getRepresentativePrice).summaryStatistics();
		Integer amount = valid.size() < 2 ? null : lastPrice - firstPrice;
		BigDecimal rate = valid.size() < 2 ? null : changeRate(firstPrice, lastPrice);
		return new MarketPriceSummaryResponse(lastPrice, stats.getMin(), stats.getMax(), amount, rate,
				first.getSnapshotDate(), last.getSnapshotDate());
	}

	public static BigDecimal changeRate(int startPrice, int endPrice) {
		return BigDecimal.valueOf((endPrice - startPrice) * 100L)
				.divide(BigDecimal.valueOf(startPrice), 2, RoundingMode.HALF_UP);
	}
}
