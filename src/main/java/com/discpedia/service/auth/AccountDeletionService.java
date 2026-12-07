package com.discpedia.service.auth;

import com.discpedia.dto.v1.P2ApiEnums.NotificationType;
import com.discpedia.entity.NotificationEntity;
import com.discpedia.repository.AiConversationRepository;
import com.discpedia.repository.AiConversationTurnRepository;
import com.discpedia.repository.AiRecommendationFeedbackRepository;
import com.discpedia.repository.AiRecommendationItemRepository;
import com.discpedia.repository.AiRecommendationSetRepository;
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
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 회원 탈퇴 시 사용자 행과 사용자에게 속한 모든 데이터를 하나의 트랜잭션에서 영구 삭제한다.
 * FK 제약을 만족하도록 자식 테이블부터 삭제한다.
 */
@RequiredArgsConstructor
@Service
public class AccountDeletionService {

	private static final Logger log = LoggerFactory.getLogger(AccountDeletionService.class);

	private final UserRepository userRepository;
	private final RefreshTokenRepository refreshTokenRepository;
	private final PushDeliveryRepository pushDeliveryRepository;
	private final NotificationRepository notificationRepository;
	private final PushDeviceRepository pushDeviceRepository;
	private final NotificationSettingsRepository notificationSettingsRepository;
	private final PriceAlertRepository priceAlertRepository;
	private final ReviewRepository reviewRepository;
	private final ReviewLikeRepository reviewLikeRepository;
	private final ReviewReportRepository reviewReportRepository;
	private final CollectionItemRepository collectionItemRepository;
	private final UserFavoriteArtistRepository userFavoriteArtistRepository;
	private final ConcertSetlistTrackRepository concertSetlistTrackRepository;
	private final ConcertReviewRepository concertReviewRepository;
	private final ConcertRecordRepository concertRecordRepository;
	private final AiConversationTurnRepository aiConversationTurnRepository;
	private final AiConversationRepository aiConversationRepository;
	private final AiRecommendationItemRepository aiRecommendationItemRepository;
	private final AiRecommendationSetRepository aiRecommendationSetRepository;
	private final AiRecommendationFeedbackRepository aiRecommendationFeedbackRepository;
	private final PortfolioSnapshotRepository portfolioSnapshotRepository;

	/**
	 * 이미 삭제된 사용자면 아무 것도 하지 않는다. 같은 요청을 재시도해도 성공으로 처리하기 위함이다.
	 */
	@Transactional
	public void delete(long userId) {
		var user = userRepository.findLockedById(userId).orElse(null);
		if (user == null) {
			log.info("account_delete_skipped user={} reason=not_found", userId);
			return;
		}

		// 내 알림·기기와, 내가 누른 좋아요로 다른 사용자에게 발행된 REVIEW_LIKE 알림(닉네임 포함)을 함께 지운다.
		String likeEventKeyPattern = NotificationEntity.reviewLikeEventKeyPatternByActor(userId);
		pushDeliveryRepository.deleteAllForUser(userId, NotificationType.REVIEW_LIKE, likeEventKeyPattern);
		int notifications = notificationRepository.deleteAllForUser(
				userId, NotificationType.REVIEW_LIKE, likeEventKeyPattern);
		pushDeviceRepository.deleteAllForUser(userId);
		notificationSettingsRepository.deleteAllForUser(userId);
		priceAlertRepository.deleteAllForUser(userId);

		// 다른 사용자 리뷰에 남아 있던 내 활성 좋아요만큼 likeCount를 되돌린 뒤 좋아요를 지운다.
		reviewRepository.decrementLikeCountsLikedBy(userId);
		reviewLikeRepository.deleteAllForUser(userId);
		// 내가 한 신고와 내 리뷰에 달린 신고를 리뷰보다 먼저 지운다.
		reviewReportRepository.deleteAllForUser(userId);
		int reviews = reviewRepository.deleteAllForUser(userId);

		int collectionItems = collectionItemRepository.deleteAllForUser(userId);
		userFavoriteArtistRepository.deleteAllForUser(userId);

		concertSetlistTrackRepository.deleteAllForUser(userId);
		concertReviewRepository.deleteAllForUser(userId);
		int concertRecords = concertRecordRepository.deleteAllForUser(userId);

		aiConversationTurnRepository.deleteAllForUser(userId);
		aiConversationRepository.deleteAllForUser(userId);
		aiRecommendationItemRepository.deleteAllForUser(userId);
		aiRecommendationSetRepository.deleteAllForUser(userId);
		aiRecommendationFeedbackRepository.deleteAllForUser(userId);

		portfolioSnapshotRepository.deleteAllForUser(userId);
		refreshTokenRepository.deleteAllForUser(userId);

		userRepository.delete(user);
		userRepository.flush();
		log.info("account_deleted user={} reviews={} collectionItems={} concertRecords={} notifications={}",
				userId, reviews, collectionItems, concertRecords, notifications);
	}
}
