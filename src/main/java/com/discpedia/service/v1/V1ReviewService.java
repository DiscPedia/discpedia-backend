package com.discpedia.service.v1;

import com.discpedia.dto.v1.ApiEnums.ReviewSort;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1ReviewDtos.CreateReviewRequest;
import com.discpedia.dto.v1.V1ReviewDtos.MyReviewResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewLikeResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewMutationResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewWriterResponse;
import com.discpedia.dto.spotify.SpotifyAlbumResponse;
import com.discpedia.exception.SpotifyApiException;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.entity.ReviewLikeEntity;
import com.discpedia.entity.ReviewLikeId;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.ReviewLikeRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.spotify.SpotifyAlbumService;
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
	private final SpotifyAlbumService spotifyAlbumService;
	private final UserRepository userRepository;

	@Transactional(readOnly = true)
	public PageResponse<ReviewResponse> reviews(Long userId, String spotifyAlbumId, ReviewSort sort, int page, int size) {
		Sort resolvedSort = switch (sort) {
			case RATING_DESC -> Sort.by(Sort.Direction.DESC, "rating");
			case RATING_ASC -> Sort.by(Sort.Direction.ASC, "rating");
			case LATEST -> Sort.by(Sort.Direction.DESC, "createdAt");
		};
		var reviews = reviewRepository.findBySpotifyAlbumIdWithUser(
				spotifyAlbumId,
				PageRequest.of(Math.max(page, 0), Math.max(size, 1), resolvedSort));
		Set<Long> likedReviewIds = likedReviewIds(userId, reviews.getContent().stream()
				.map(ReviewEntity::getId)
				.toList());
		return V1PageSupport.toResponse(reviews, review -> toReviewResponse(review, likedReviewIds.contains(review.getId())));
	}

	@Transactional
	public ReviewMutationResponse create(Long userId, String spotifyAlbumId, CreateReviewRequest request) {
		UserEntity user = userRepository.findById(userId)
				.orElseThrow(() -> notFound("USER_NOT_FOUND", "User not found"));
		if (reviewRepository.existsByUserIdAndSpotifyAlbumId(userId, spotifyAlbumId)) {
			throw new V1ApiException(HttpStatus.CONFLICT, "REVIEW_ALREADY_EXISTS", "Review already exists");
		}
		SpotifyAlbumResponse album = spotifyAlbum(spotifyAlbumId);
		return toMutationResponse(reviewRepository.save(ReviewEntity.create(
				user,
				album.id(),
				nullToEmpty(album.name()),
				artistNames(album),
				coverImageUrl(album),
				request.rating(),
				request.content())));
	}

	@Transactional
	public ReviewMutationResponse update(Long userId, Long reviewId, CreateReviewRequest request) {
		ReviewEntity review = reviewRepository.findById(reviewId)
				.orElseThrow(() -> notFound("REVIEW_NOT_FOUND", "Review not found"));
		requireOwner(review, userId);
		review.update(request.rating(), request.content());
		return toMutationResponse(review);
	}

	@Transactional
	public void delete(Long userId, Long reviewId) {
		ReviewEntity review = reviewRepository.findById(reviewId)
				.orElseThrow(() -> notFound("REVIEW_NOT_FOUND", "Review not found"));
		requireOwner(review, userId);
		reviewRepository.delete(review);
	}

	@Transactional
	public ReviewLikeResponse like(Long userId, Long reviewId) {
		ReviewEntity review = reviewRepository.findByIdForUpdate(reviewId)
				.orElseThrow(() -> notFound("REVIEW_NOT_FOUND", "Review not found"));
		if (!reviewLikeRepository.existsById(new ReviewLikeId(userId, reviewId))) {
			UserEntity user = userRepository.findById(userId)
					.orElseThrow(() -> notFound("USER_NOT_FOUND", "User not found"));
			reviewLikeRepository.save(ReviewLikeEntity.create(user, review));
			review.incrementLikeCount();
		}
		return new ReviewLikeResponse(review.getId(), review.getLikeCount(), true);
	}

	@Transactional
	public ReviewLikeResponse unlike(Long userId, Long reviewId) {
		ReviewEntity review = reviewRepository.findByIdForUpdate(reviewId)
				.orElseThrow(() -> notFound("REVIEW_NOT_FOUND", "Review not found"));
		if (reviewLikeRepository.deleteByUserIdAndReviewId(userId, reviewId) > 0) {
			review.decrementLikeCount();
		}
		return new ReviewLikeResponse(review.getId(), review.getLikeCount(), false);
	}

	@Transactional(readOnly = true)
	public PageResponse<MyReviewResponse> myReviews(Long userId, int page, int size) {
		return V1PageSupport.toResponse(
				reviewRepository.findByUserId(
						userId,
						PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by(Sort.Direction.DESC, "createdAt"))),
				review -> new MyReviewResponse(
						review.getId(),
						V1AlbumMapper.toBrief(review),
						review.getRating(),
						review.getContent(),
						toLocalDateTime(review.getCreatedAt())));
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

	private static ReviewMutationResponse toMutationResponse(ReviewEntity review) {
		return new ReviewMutationResponse(
				review.getId(),
				review.getSpotifyAlbumId(),
				review.getRating(),
				review.getContent(),
				toLocalDateTime(review.getCreatedAt()));
	}

	private SpotifyAlbumResponse spotifyAlbum(String spotifyAlbumId) {
		try {
			return spotifyAlbumService.getAlbum(spotifyAlbumId, null);
		} catch (SpotifyApiException ex) {
			if (ex.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
				throw notFound("ALBUM_NOT_FOUND", "Album not found");
			}
			throw ex;
		}
	}

	private static String artistNames(SpotifyAlbumResponse album) {
		if (album.artists() == null || album.artists().isEmpty()) {
			return "";
		}
		return album.artists().stream()
				.map(artist -> artist.name() == null ? "" : artist.name())
				.filter(name -> !name.isBlank())
				.collect(Collectors.joining(", "));
	}

	private static String coverImageUrl(SpotifyAlbumResponse album) {
		if (album.images() == null || album.images().isEmpty()) {
			return null;
		}
		return album.images().get(0).url();
	}

	private static String nullToEmpty(String value) {
		return value == null ? "" : value;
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
