package com.discpedia.service.v1;

import com.discpedia.dto.v1.V1PortfolioDtos.CategoryDistributionResponse;
import com.discpedia.dto.v1.V1PortfolioDtos.PortfolioReportResponse;
import com.discpedia.dto.v1.V1PortfolioDtos.ValueHistoryResponse;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.repository.CollectionItemRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1PortfolioService {

	private final CollectionItemRepository collectionItemRepository;

	@Transactional(readOnly = true)
	public PortfolioReportResponse report(Long userId, int months) {
		List<CollectionItemEntity> items = collectionItemRepository.findByUserId(userId);
		int totalValue = items.stream().mapToInt(CollectionItemEntity::getCurrentEstimatedPrice).sum();
		int purchaseValue = items.stream().mapToInt(CollectionItemEntity::getPurchasePrice).sum();
		int changeAmount = totalValue - purchaseValue;
		double changeRate = purchaseValue == 0 ? 0.0 : round1((double) changeAmount / purchaseValue * 100.0);
		return new PortfolioReportResponse(
				totalValue,
				changeAmount,
				changeRate,
				items.size(),
				valueHistory(totalValue, months),
				genreDistribution(items));
	}

	private static List<ValueHistoryResponse> valueHistory(int totalValue, int months) {
		int safeMonths = Math.min(Math.max(months, 1), 24);
		YearMonth current = YearMonth.now();
		return java.util.stream.IntStream.range(0, safeMonths)
				.mapToObj(index -> current.minusMonths(safeMonths - 1L - index))
				.map(month -> new ValueHistoryResponse(
						month.toString(),
						month.getMonthValue() + "월",
						totalValue))
				.toList();
	}

	private static List<CategoryDistributionResponse> genreDistribution(List<CollectionItemEntity> items) {
		Map<String, Long> counts = items.stream()
				.collect(Collectors.groupingBy(
						item -> categoryKey(item.getAlbumCategoryPath()),
						Collectors.counting()));
		int total = items.size();
		return counts.entrySet().stream()
				.sorted(Map.Entry.<String, Long>comparingByValue().reversed())
				.map(entry -> new CategoryDistributionResponse(
						entry.getKey(),
						categoryLabel(entry.getKey()),
						entry.getValue().intValue(),
						total == 0 ? 0.0 : round1((double) entry.getValue() / total * 100.0)))
				.toList();
	}

	private static String categoryKey(String categoryPath) {
		return categoryPath == null || categoryPath.isBlank() ? "UNKNOWN" : categoryPath;
	}

	private static String categoryLabel(String categoryPath) {
		if ("UNKNOWN".equals(categoryPath)) {
			return "기타";
		}
		int separator = categoryPath.lastIndexOf('>');
		return separator >= 0 && separator < categoryPath.length() - 1
				? categoryPath.substring(separator + 1)
				: categoryPath;
	}

	private static double round1(double value) {
		return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
	}
}
