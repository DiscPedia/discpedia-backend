package com.discpedia.service.ai;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.V1AiDtos.AnalysisCounts;
import com.discpedia.dto.v1.V1AiDtos.RecommendationCard;
import com.discpedia.dto.v1.V1AiDtos.RecommendationStatus;
import com.discpedia.dto.v1.V1AiDtos.WeeklyRecommendationResponse;
import com.discpedia.entity.AiRecommendationFeedbackEntity;
import com.discpedia.entity.AiRecommendationFeedbackId;
import com.discpedia.entity.AiRecommendationItemEntity;
import com.discpedia.entity.AiRecommendationSetEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.AiRecommendationFeedbackRepository;
import com.discpedia.repository.AiRecommendationItemRepository;
import com.discpedia.repository.AiRecommendationSetRepository;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class AiRecommendationStore {

	private final AiRecommendationSetRepository sets;
	private final AiRecommendationItemRepository items;
	private final AiRecommendationFeedbackRepository feedback;
	private final CollectionItemRepository collections;
	private final UserRepository users;
	private final Clock clock;

	@Transactional(readOnly = true)
	public WeeklyRecommendationResponse current(long userId, LocalDate week, int limit) {
		return sets.findFirstByUserIdAndWeekStartLessThanEqualOrderByWeekStartDesc(userId, week)
				.map(set -> response(userId, set, week, limit))
				.orElseGet(() -> new WeeklyRecommendationResponse(RecommendationStatus.NOT_GENERATED, null, null,
						false, null, List.of(), new AnalysisCounts(0, 0, 0), List.of()));
	}

	@Transactional(readOnly = true)
	public long version(long userId, LocalDate week) {
		return sets.findByUserIdAndWeekStart(userId, week).map(AiRecommendationSetEntity::getVersion).orElse(0L);
	}

	@Transactional(readOnly = true)
	public Set<Long> excluded(long userId) {
		var excluded = new HashSet<>(collections.findAlbumIdsByUserIdAndStatus(userId, CollectionStatus.OWNED));
		excluded.addAll(feedback.findDismissedAlbumIds(userId));
		return excluded;
	}

	@Transactional
	public WeeklyRecommendationResponse publish(long userId, LocalDate week, long expectedVersion, Generated result) {
		UserEntity user = lockUser(userId);
		var set = sets.findByUserIdAndWeekStart(userId, week)
				.orElseGet(() -> AiRecommendationSetEntity.create(user, week));
		if (set.getVersion() != expectedVersion) {
			throw new V1ApiException(HttpStatus.CONFLICT, "AI_RECOMMENDATION_REFRESH_CONFLICT",
					"Recommendations have already been refreshed");
		}

		Instant now = clock.instant();
		var counts = result.counts();
		set.publish(result.summary(), result.tags(), counts.owned(), counts.reviews(), counts.wishlist(), now);
		boolean replacing = set.getId() != null;
		sets.save(set);
		if (replacing) {
			items.deleteForSet(set.getId());
		}

		Set<Long> excluded = excluded(userId);
		var replacements = new ArrayList<AiRecommendationItemEntity>();
		for (AiVerifiedAlbum album : result.albums()) {
			if (!excluded.contains(album.albumId())) {
				replacements.add(AiRecommendationItemEntity.create(set, replacements.size() + 1, album.albumId(),
						album.title(), album.artistName(), album.coverImageUrl(), album.mediaType(), album.salePrice(),
						album.usedPrice(), album.usedPriceObservedDate(), now, album.reason()));
			}
		}
		items.saveAll(replacements);
		return response(userId, set, week, AiModelOutput.MAX_ITEMS);
	}

	@Transactional
	public void dismiss(long userId, long albumId) {
		UserEntity user = lockUser(userId);
		if (feedback.existsById(new AiRecommendationFeedbackId(userId, albumId))) {
			return;
		}
		if (!items.existsByRecommendationSetUserIdAndAlbumId(userId, albumId)) {
			throw new V1ApiException(HttpStatus.NOT_FOUND, "AI_RECOMMENDATION_NOT_FOUND", "Recommendation not found");
		}
		feedback.save(AiRecommendationFeedbackEntity.dismissed(user, albumId, clock.instant()));
	}

	private WeeklyRecommendationResponse response(long userId, AiRecommendationSetEntity set, LocalDate week, int limit) {
		Set<Long> dismissed = feedback.findDismissedAlbumIds(userId);
		Set<Long> wishlist = collections.findAlbumIdsByUserIdAndStatus(userId, CollectionStatus.WISHLIST);
		List<RecommendationCard> cards = items.findByRecommendationSetIdOrderByPosition(set.getId()).stream()
				.filter(item -> !dismissed.contains(item.getAlbumId()))
				.limit(limit)
				.map(item -> new RecommendationCard(item.getAlbumId(), item.getTitle(), item.getArtistName(),
						item.getCoverImageUrl(), item.getMediaType(), item.getSalePrice(), item.getUsedPrice(),
						item.getUsedPriceObservedDate(), item.getReason(), wishlist.contains(item.getAlbumId())))
				.toList();
		var status = cards.isEmpty() ? RecommendationStatus.NO_MATCH : RecommendationStatus.READY;
		return new WeeklyRecommendationResponse(status, set.getWeekStart(), set.getGeneratedAt(),
				set.getWeekStart().isBefore(week), set.getTasteSummary(), set.tags(),
				new AnalysisCounts(set.getOwnedCount(), set.getReviewCount(), set.getWishlistCount()), cards);
	}

	private UserEntity lockUser(long userId) {
		return users.findLockedById(userId)
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
	}

	record Generated(String summary, List<String> tags, AnalysisCounts counts, List<AiVerifiedAlbum> albums) {
	}
}
