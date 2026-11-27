package com.discpedia.dto.v1;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.AiRecommendationFeedbackEntity.Action;
import com.discpedia.service.ai.AiSearchCriteria;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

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

	public record ChatRequest(@NotBlank @Size(max = 500) String text, @Valid AiSearchCriteria previousCriteria) {
	}

	public record ChatResponse(String reply, AiSearchCriteria criteria, List<RecommendationCard> items,
			List<String> suggestedReplies) {
	}

	public record ConversationResponse(UUID conversationId, int lastTurnNumber, Instant createdAt, Instant updatedAt) {
	}

	public record ConversationMessageRequest(@NotNull UUID clientMessageId, @NotBlank @Size(max = 500) String text) {
	}

	public record ConversationMessageResponse(int turnNumber, UUID clientMessageId, String text,
			ChatResponse response, Instant createdAt) {
	}
}
