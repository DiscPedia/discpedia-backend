package com.discpedia.dto.v1;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public final class V1PortfolioDtos {

	private V1PortfolioDtos() {
	}

	public record PortfolioReportResponse(
			@Schema(example = "1274000") int totalValue,
			@Schema(example = "24000") int monthlyChangeAmount,
			@Schema(example = "15.2") double monthlyChangeRate,
			@Schema(example = "25") int albumCount,
			List<ValueHistoryResponse> valueHistory,
			List<CategoryDistributionResponse> genreDistribution) {
	}

	public record ValueHistoryResponse(
			@Schema(example = "2025-10") String month,
			@Schema(example = "10월") String label,
			@Schema(example = "320000") int value) {
	}

	public record CategoryDistributionResponse(
			@Schema(example = "음반>가요>LP") String genre,
			@Schema(example = "LP") String label,
			@Schema(example = "8") int count,
			@Schema(example = "32.0") double ratio) {
	}
}
