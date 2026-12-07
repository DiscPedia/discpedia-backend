package com.discpedia.service.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.ApiEnums.ReviewReportReason;
import com.discpedia.dto.v1.P2ApiEnums.AttendanceStatus;
import com.discpedia.dto.v1.P2ApiEnums.NotificationType;
import com.discpedia.dto.v1.P2ApiEnums.PriceAlertCondition;
import com.discpedia.dto.v1.P2ApiEnums.PriceAlertRepeatPolicy;
import com.discpedia.entity.AiConversationEntity;
import com.discpedia.entity.AiConversationTurnEntity;
import com.discpedia.entity.AiRecommendationFeedbackEntity;
import com.discpedia.entity.AiRecommendationItemEntity;
import com.discpedia.entity.AiRecommendationSetEntity;
import com.discpedia.entity.ArtistEntity;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.ConcertRecordEntity;
import com.discpedia.entity.ConcertReviewEntity;
import com.discpedia.entity.ConcertSetlistTrackEntity;
import com.discpedia.entity.NotificationEntity;
import com.discpedia.entity.NotificationSettingsEntity;
import com.discpedia.entity.PortfolioSnapshotEntity;
import com.discpedia.entity.PriceAlertEntity;
import com.discpedia.entity.PushDeliveryEntity;
import com.discpedia.entity.PushDeviceEntity;
import com.discpedia.entity.RefreshTokenEntity;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.entity.ReviewLikeEntity;
import com.discpedia.entity.ReviewReportEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.entity.UserFavoriteArtistEntity;
import com.discpedia.repository.AiConversationRepository;
import com.discpedia.repository.AiConversationTurnRepository;
import com.discpedia.repository.AiRecommendationFeedbackRepository;
import com.discpedia.repository.AiRecommendationItemRepository;
import com.discpedia.repository.AiRecommendationSetRepository;
import com.discpedia.repository.ArtistRepository;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.ConcertRecordRepository;
import com.discpedia.repository.ConcertReviewRepository;
import com.discpedia.repository.ConcertSetlistTrackRepository;
import com.discpedia.repository.NotificationRepository;
import com.discpedia.repository.NotificationSettingsRepository;
import com.discpedia.repository.PortfolioSnapshotRepository;
import com.discpedia.repository.PriceAlertRepository;
import com.discpedia.repository.PushDeliveryRepository;
import com.discpedia.repository.PushDeviceRepository;
import com.discpedia.repository.RefreshTokenRepository;
import com.discpedia.repository.ReviewLikeRepository;
import com.discpedia.repository.ReviewReportRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserFavoriteArtistRepository;
import com.discpedia.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(AccountDeletionService.class)
class AccountDeletionServiceTests {

	private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");

	@Autowired
	private AccountDeletionService accountDeletionService;
	@Autowired
	private EntityManager entityManager;
	@Autowired
	private UserRepository users;
	@Autowired
	private RefreshTokenRepository refreshTokens;
	@Autowired
	private ReviewRepository reviews;
	@Autowired
	private ReviewLikeRepository reviewLikes;
	@Autowired
	private ReviewReportRepository reviewReports;
	@Autowired
	private CollectionItemRepository collectionItems;
	@Autowired
	private ArtistRepository artists;
	@Autowired
	private UserFavoriteArtistRepository favoriteArtists;
	@Autowired
	private ConcertRecordRepository concertRecords;
	@Autowired
	private ConcertReviewRepository concertReviews;
	@Autowired
	private ConcertSetlistTrackRepository setlistTracks;
	@Autowired
	private AiConversationRepository aiConversations;
	@Autowired
	private AiConversationTurnRepository aiTurns;
	@Autowired
	private AiRecommendationSetRepository aiSets;
	@Autowired
	private AiRecommendationItemRepository aiItems;
	@Autowired
	private AiRecommendationFeedbackRepository aiFeedback;
	@Autowired
	private NotificationRepository notifications;
	@Autowired
	private NotificationSettingsRepository notificationSettings;
	@Autowired
	private PushDeviceRepository pushDevices;
	@Autowired
	private PushDeliveryRepository pushDeliveries;
	@Autowired
	private PriceAlertRepository priceAlerts;
	@Autowired
	private PortfolioSnapshotRepository portfolioSnapshots;

	@Test
	void deletesUserAndEveryOwnedRowWhileKeepingOtherUsersData() {
		UserEntity owner = user("owner");
		UserEntity other = user("other");
		UserEntity third = user("third");
		ArtistEntity artist = artists.save(ArtistEntity.create("deletion-artist", "탈퇴 아티스트", "ㅌ"));

		ReviewEntity ownerReview = reviews.save(review(owner, 100L));
		ReviewEntity otherReview = reviews.save(review(other, 200L));
		like(other, ownerReview);
		like(owner, otherReview);
		like(third, otherReview);
		reviewReports.save(ReviewReportEntity.create(ownerReview, other, ReviewReportReason.SPAM, null));
		reviewReports.save(ReviewReportEntity.create(otherReview, owner, ReviewReportReason.ABUSE, "욕설"));
		ReviewReportEntity reportByThird = reviewReports.save(
				ReviewReportEntity.create(otherReview, third, ReviewReportReason.OTHER, null));
		NotificationEntity ownerInbox = notifications.save(NotificationEntity.forReviewLike(ownerReview, other, NOW));
		NotificationEntity likeByOwner = notifications.save(NotificationEntity.forReviewLike(otherReview, owner, NOW));
		NotificationEntity likeByThird = notifications.save(NotificationEntity.forReviewLike(otherReview, third, NOW));
		notifications.save(NotificationEntity.forPriceAlert(owner, NotificationType.PRICE_TARGET_REACHED, 300L,
				"가격 알림", "목표가 도달", null, NOW, "price:1"));

		PushDeviceEntity ownerDevice = pushDevices.save(device(owner, "a"));
		PushDeviceEntity otherDevice = pushDevices.save(device(other, "b"));
		pushDeliveries.save(PushDeliveryEntity.schedule(ownerInbox, ownerDevice, NOW));
		pushDeliveries.save(PushDeliveryEntity.schedule(likeByOwner, otherDevice, NOW));
		pushDeliveries.save(PushDeliveryEntity.schedule(likeByThird, otherDevice, NOW));
		notificationSettings.save(NotificationSettingsEntity.defaults(owner));
		notificationSettings.save(NotificationSettingsEntity.defaults(other));

		collectionItems.save(collectionItem(owner, 100L, CollectionStatus.OWNED));
		collectionItems.save(collectionItem(owner, 101L, CollectionStatus.WISHLIST));
		collectionItems.save(collectionItem(other, 100L, CollectionStatus.OWNED));
		favoriteArtists.save(UserFavoriteArtistEntity.create(owner, artist));
		favoriteArtists.save(UserFavoriteArtistEntity.create(other, artist));

		ConcertRecordEntity ownerConcert = concertRecords.save(concert(owner, artist));
		concertReviews.save(ConcertReviewEntity.create(ownerConcert, 5, "좋은 공연", NOW));
		setlistTracks.save(ConcertSetlistTrackEntity.create(ownerConcert, 1, "첫 곡", null, false, null));
		ConcertRecordEntity otherConcert = concertRecords.save(concert(other, artist));
		setlistTracks.save(ConcertSetlistTrackEntity.create(otherConcert, 1, "첫 곡", null, false, null));

		AiConversationEntity conversation = AiConversationEntity.create(owner, NOW);
		conversation.appendTurn(NOW, 0, null);
		aiConversations.save(conversation);
		aiTurns.save(AiConversationTurnEntity.create(conversation, UUID.randomUUID(), "추천해줘", "{}", NOW));
		aiConversations.save(AiConversationEntity.create(other, NOW));
		AiRecommendationSetEntity set = AiRecommendationSetEntity.create(owner, LocalDate.of(2026, 11, 30));
		set.publish("요약", List.of("태그"), 1, 1, 1, NOW);
		aiSets.save(set);
		aiItems.save(AiRecommendationItemEntity.create(set, 1, 400L, "추천 음반", "아티스트", null, MediaType.LP,
				30_000, null, null, NOW, "이유"));
		aiFeedback.save(AiRecommendationFeedbackEntity.dismissed(owner, 500L, NOW));

		priceAlerts.save(PriceAlertEntity.create(owner, 300L, "Test LP", "Test artist", null, MediaType.LP,
				MusicGenre.JAZZ, PriceAlertCondition.AT_OR_BELOW, 35_000, null, PriceAlertRepeatPolicy.ONCE, true, NOW));
		portfolioSnapshots.save(PortfolioSnapshotEntity.create(owner, LocalDate.of(2026, 11, 30), 18_000, 1, 0, NOW));
		portfolioSnapshots.save(PortfolioSnapshotEntity.create(other, LocalDate.of(2026, 11, 30), 18_000, 1, 0, NOW));
		refreshTokens.save(RefreshTokenEntity.create(owner, "a".repeat(64), UUID.randomUUID().toString(),
				NOW.plusSeconds(3600)));
		refreshTokens.save(RefreshTokenEntity.create(other, "b".repeat(64), UUID.randomUUID().toString(),
				NOW.plusSeconds(3600)));
		entityManager.flush();
		entityManager.clear();

		accountDeletionService.delete(owner.getId());
		entityManager.flush();
		entityManager.clear();

		assertThat(users.findById(owner.getId())).isEmpty();
		assertThat(users.findById(other.getId())).isPresent();
		assertThat(refreshTokens.findAll()).extracting(token -> token.getUser().getId()).containsOnly(other.getId());
		assertThat(reviews.findAll()).extracting(ReviewEntity::getId).containsExactly(otherReview.getId());
		assertThat(reviews.findById(otherReview.getId()).orElseThrow().getLikeCount()).isEqualTo(1);
		assertThat(reviewLikes.findAll()).extracting(like -> like.getUser().getId()).containsExactly(third.getId());
		assertThat(reviewReports.findAll()).extracting(ReviewReportEntity::getId).containsExactly(reportByThird.getId());
		assertThat(notifications.findAll()).extracting(NotificationEntity::getId).containsExactly(likeByThird.getId());
		assertThat(pushDevices.findAll()).extracting(PushDeviceEntity::getId).containsExactly(otherDevice.getId());
		assertThat(pushDeliveries.findAll()).extracting(delivery -> delivery.getNotification().getId())
				.containsExactly(likeByThird.getId());
		assertThat(notificationSettings.findAll()).extracting(NotificationSettingsEntity::getUserId)
				.containsExactly(other.getId());
		assertThat(collectionItems.findByUserId(owner.getId())).isEmpty();
		assertThat(collectionItems.findByUserId(other.getId())).hasSize(1);
		assertThat(favoriteArtists.findByUserIdWithArtist(owner.getId())).isEmpty();
		assertThat(favoriteArtists.findByUserIdWithArtist(other.getId())).hasSize(1);
		assertThat(artists.findById(artist.getId())).isPresent();
		assertThat(concertRecords.findAll()).extracting(ConcertRecordEntity::getId).containsExactly(otherConcert.getId());
		assertThat(concertReviews.findAll()).isEmpty();
		assertThat(setlistTracks.findAll()).hasSize(1);
		assertThat(aiConversations.findAll()).extracting(c -> c.getUser().getId()).containsExactly(other.getId());
		assertThat(aiTurns.findAll()).isEmpty();
		assertThat(aiSets.findAll()).isEmpty();
		assertThat(aiItems.findAll()).isEmpty();
		assertThat(aiFeedback.findAll()).isEmpty();
		assertThat(priceAlerts.findAll()).isEmpty();
		assertThat(portfolioSnapshots.findAll()).extracting(s -> s.getUser().getId()).containsExactly(other.getId());
	}

	@Test
	void deletingMissingUserIsNoOp() {
		UserEntity other = user("still-here");

		accountDeletionService.delete(other.getId() + 1_000);
		accountDeletionService.delete(other.getId());
		accountDeletionService.delete(other.getId());
		entityManager.flush();

		assertThat(users.findById(other.getId())).isEmpty();
	}

	private UserEntity user(String providerId) {
		return users.save(UserEntity.oauth("kakao", "deletion-" + providerId, null, providerId, null));
	}

	private void like(UserEntity user, ReviewEntity review) {
		reviewLikes.save(ReviewLikeEntity.create(user, review));
		review.incrementLikeCount();
	}

	private static ReviewEntity review(UserEntity user, long albumId) {
		return ReviewEntity.create(user, albumId, "Album " + albumId, "Artist", null, 4.5, "좋아요");
	}

	private static PushDeviceEntity device(UserEntity user, String hashChar) {
		PushDeviceEntity device = PushDeviceEntity.forInstallation(user, UUID.randomUUID());
		device.register("fixture-fcm-token-" + hashChar, hashChar.repeat(64), "1.0.0", NOW);
		return device;
	}

	private static ConcertRecordEntity concert(UserEntity user, ArtistEntity artist) {
		return ConcertRecordEntity.create(user, artist, null, "단독 공연", LocalDate.of(2026, 9, 12), null, null,
				AttendanceStatus.ATTENDED, "올림픽홀", null, null, NOW);
	}

	private static CollectionItemEntity collectionItem(UserEntity user, long albumId, CollectionStatus status) {
		return CollectionItemEntity.create(user, albumId, "Album " + albumId, "Artist", "2026-06-01", MediaType.CD,
				"음반>가요>CD", null, 20_000, 18_000, status, AlbumCondition.NEW,
				status == CollectionStatus.OWNED ? 18_000 : 0, null, null, null);
	}
}
