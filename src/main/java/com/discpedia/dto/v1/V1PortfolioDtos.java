package com.discpedia.dto.v1;

import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class V1PortfolioDtos {

	private V1PortfolioDtos() {
	}

	public record PortfolioReportResponse(
			@Schema(description = "OWNED 항목 평가 금액 합계(KRW)") long totalValue,
			int ownedCount,
			@Schema(description = "유효 시세가 없어 기존 추정가를 사용한 항목 수") int fallbackCount,
			@Schema(nullable = true, description = "전월 마지막 저장 총액 대비 변화액. 비교 기록이 없으면 null") Long changeAmount,
			@Schema(nullable = true, description = "전월 대비 가치 변화율. 비교 기록이 없거나 전월 총액이 0이면 null") Double changeRate,
			@Schema(nullable = true, description = "전월 비교 기준일") LocalDate comparisonDate,
			@Schema(description = "현재 총액 계산 시각. 시세는 최신 유효 저장값 사용") Instant asOf,
			List<PortfolioValuePoint> valueHistory,
			List<GenreDistribution> genreDistribution) {
	}

	public record PortfolioValuePoint(
			@Schema(example = "2026-10") String month,
			LocalDate snapshotDate,
			long totalValue,
			int ownedCount,
			int fallbackCount) {
	}

	public record GenreDistribution(MusicGenre genre, int count, double percentage) {
	}
}
