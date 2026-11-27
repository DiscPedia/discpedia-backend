package com.discpedia.dto.v1;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.AiRecommendationFeedbackEntity.Action;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class V1AiDtos {

	private V1AiDtos() {
	}

	public enum RecommendationStatus {
		NOT_GENERATED, READY, NO_MATCH
	}

	public record FeedbackRequest(@NotNull Action action) {
	}

	public record AnalysisCounts(int owned, int reviews, int wishlist) {
	}

	public record RecommendationCard(long albumId, String title, String artistName, String coverImageUrl,
			MediaType mediaType, Integer salePrice, Integer usedPrice, LocalDate usedPriceObservedDate,
			String reason, boolean wishlisted) {
	}

	public record WeeklyRecommendationResponse(RecommendationStatus status, LocalDate weekStart, Instant generatedAt,
			boolean stale, String tasteSummary, List<String> tasteTags, AnalysisCounts analysisCounts,
			List<RecommendationCard> items) {
	}
}
