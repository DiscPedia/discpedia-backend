package com.discpedia.service.v1;

import com.discpedia.dto.v1.ApiEnums.ReviewSort;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1ReviewDtos.CreateReviewRequest;
import com.discpedia.dto.v1.V1ReviewDtos.MyReviewResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewLikeResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewMutationResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewWriterResponse;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.entity.ReviewLikeEntity;
import com.discpedia.entity.ReviewLikeId;
import com.discpedia.entity.ReviewReportEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.ReviewLikeRepository;
import com.discpedia.repository.ReviewReportRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.notification.NotificationQueue;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1ReviewService {

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	private final ReviewRepository reviewRepository;
	private final ReviewLikeRepository reviewLikeRepository;
	private final ReviewReportRepository reviewReportRepository;
	private final V1AlbumService albumService;
	private final UserRepository userRepository;
	private final NotificationQueue notifications;

	@Transactional(readOnly = true)
	public PageResponse<ReviewResponse> reviews(Long userId, Long aladinItemId, ReviewSort sort, int page, int size) {
		Sort resolvedSort = switch (sort) {
			case RATING_DESC -> Sort.by(Sort.Direction.DESC, "rating");
			case RATING_ASC -> Sort.by(Sort.Direction.ASC, "rating");
			case LATEST -> Sort.by(Sort.Direction.DESC, "createdAt");
		};
		var reviews = reviewRepository.findVisibleByAladinItemIdWithUser(
				aladinItemId,
				userId,
				ReviewReportEntity.HIDE_THRESHOLD,
				PageRequest.of(Math.max(page, 0), Math.max(size, 1), resolvedSort));
		Set<Long> likedReviewIds = likedReviewIds(userId, reviews.getContent().stream()
				.map(ReviewEntity::getId)
				.toList());
		return V1PageSupport.toResponse(reviews, review -> toReviewResponse(review, likedReviewIds.contains(review.getId())));
	}

	@Transactional
	public ReviewMutationResponse create(Long userId, Long aladinItemId, CreateReviewRequest request) {
		UserEntity user = userRepository.findById(userId)
				.orElseThrow(() -> notFound("USER_NOT_FOUND", "User not found"));
		if (reviewRepository.existsByUserIdAndAladinItemId(userId, aladinItemId)) {
			throw new V1ApiException(HttpStatus.CONFLICT, "REVIEW_ALREADY_EXISTS", "Review already exists");
		}
		var album = albumService.requireAlbum(aladinItemId);
		return toMutationResponse(reviewRepository.save(ReviewEntity.create(
				user,
				album.id(),
				album.title(),
				album.artist(),
				album.coverUrl(),
				request.rating(),
				request.content())), false);
	}

	@Transactional
	public ReviewMutationResponse update(Long userId, Long reviewId, CreateReviewRequest request) {
		ReviewEntity review = reviewRepository.findById(reviewId)
				.orElseThrow(() -> notFound("REVIEW_NOT_FOUND", "Review not found"));
		requireOwner(review, userId);
		review.update(request.rating(), request.content());
		return toMutationResponse(review, !hiddenReviewIds(List.of(reviewId)).isEmpty());
	}

	@Transactional
	public void delete(Long userId, Long reviewId) {
		ReviewEntity review = reviewRepository.findByIdForUpdate(reviewId)
				.orElseThrow(() -> notFound("REVIEW_NOT_FOUND", "Review not found"));
		requireOwner(review, userId);
		reviewLikeRepository.deleteForReview(reviewId);
		reviewReportRepository.deleteForReview(reviewId);
		reviewRepository.delete(review);
	}

	@Transactional
	public ReviewLikeResponse like(Long userId, Long reviewId) {
		ReviewEntity review = reviewRepository.findByIdForUpdate(reviewId)
				.orElseThrow(() -> notFound("REVIEW_NOT_FOUND", "Review not found"));
		var existing = reviewLikeRepository.findById(new ReviewLikeId(userId, reviewId));
		if (existing.isEmpty()) {
			UserEntity user = userRepository.findById(userId)
					.orElseThrow(() -> notFound("USER_NOT_FOUND", "User not found"));
			reviewLikeRepository.save(ReviewLikeEntity.create(user, review));
			review.incrementLikeCount();
			notifications.publishReviewLike(review, user);
		}
		else if (!existing.get().isActive()) {
			existing.get().reactivate();
			review.incrementLikeCount();
		}
		return new ReviewLikeResponse(review.getId(), review.getLikeCount(), true);
	}

	@Transactional
	public ReviewLikeResponse unlike(Long userId, Long reviewId) {
		ReviewEntity review = reviewRepository.findByIdForUpdate(reviewId)
				.orElseThrow(() -> notFound("REVIEW_NOT_FOUND", "Review not found"));
		if (reviewLikeRepository.deactivate(userId, reviewId) > 0) {
			review.decrementLikeCount();
		}
		return new ReviewLikeResponse(review.getId(), review.getLikeCount(), false);
	}

	@Transactional(readOnly = true)
	public PageResponse<MyReviewResponse> myReviews(Long userId, int page, int size) {
		var reviews = reviewRepository.findByUserId(
				userId,
				PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by(Sort.Direction.DESC, "createdAt")));
		Set<Long> hiddenReviewIds = hiddenReviewIds(reviews.getContent().stream().map(ReviewEntity::getId).toList());
		return V1PageSupport.toResponse(
				reviews,
				review -> new MyReviewResponse(
						review.getId(),
						V1AlbumMapper.toBrief(review),
						review.getRating(),
						review.getContent(),
						toLocalDateTime(review.getCreatedAt()),
						hiddenReviewIds.contains(review.getId())));
	}

	private Set<Long> hiddenReviewIds(List<Long> reviewIds) {
		if (reviewIds.isEmpty()) {
			return Set.of();
		}
		return Set.copyOf(reviewReportRepository.findHiddenReviewIds(reviewIds, ReviewReportEntity.HIDE_THRESHOLD));
	}

	private Set<Long> likedReviewIds(Long userId, List<Long> reviewIds) {
		if (reviewIds.isEmpty()) {
			return Set.of();
		}
		return reviewLikeRepository.findLikedReviewIds(userId, reviewIds).stream().collect(Collectors.toSet());
	}

	private static ReviewResponse toReviewResponse(ReviewEntity review, boolean likedByMe) {
		UserEntity user = review.getUser();
		return new ReviewResponse(
				review.getId(),
				new ReviewWriterResponse(
						user.getId().toString(),
						user.getNickname(),
						profileInitial(user.getNickname())),
				review.getRating(),
				review.getContent(),
				review.getLikeCount(),
				likedByMe,
				review.getCommentCount(),
				toLocalDateTime(review.getCreatedAt()));
	}

	private static ReviewMutationResponse toMutationResponse(ReviewEntity review, boolean hidden) {
		return new ReviewMutationResponse(
				review.getId(),
				review.getAladinItemId(),
				review.getRating(),
				review.getContent(),
				toLocalDateTime(review.getCreatedAt()),
				hidden);
	}

	private static void requireOwner(ReviewEntity review, Long userId) {
		if (!review.getUser().getId().equals(userId)) {
			throw new V1ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Forbidden");
		}
	}

	private static String profileInitial(String nickname) {
		return nickname == null || nickname.isBlank() ? "" : nickname.substring(0, 1);
	}

	private static LocalDateTime toLocalDateTime(java.time.Instant instant) {
		return LocalDateTime.ofInstant(instant, SEOUL);
	}

	private static V1ApiException notFound(String code, String message) {
		return new V1ApiException(HttpStatus.NOT_FOUND, code, message);
	}
}
