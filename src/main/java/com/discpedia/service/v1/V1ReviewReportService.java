package com.discpedia.service.v1;

import com.discpedia.dto.v1.ApiEnums.ReviewReportReason;
import com.discpedia.dto.v1.V1ReviewDtos.ReportReviewRequest;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewReportResponse;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.entity.ReviewReportEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.ReviewReportRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 음반 리뷰 신고. 신고한 사용자에게는 해당 리뷰를 즉시 숨기고,
 * 서로 다른 사용자 {@link ReviewReportEntity#HIDE_THRESHOLD}명 이상이 신고하면 모든 사용자의 공개 목록에서 숨긴다.
 */
@RequiredArgsConstructor
@Service
public class V1ReviewReportService {

	private static final Logger log = LoggerFactory.getLogger(V1ReviewReportService.class);

	private final ReviewRepository reviewRepository;
	private final ReviewReportRepository reviewReportRepository;
	private final UserRepository userRepository;

	/**
	 * 같은 사용자가 같은 리뷰를 다시 신고하면 새 신고를 만들지 않고 기존 신고를 반환한다.
	 * 리뷰 행을 잠가 같은 리뷰에 대한 동시 신고를 직렬화한다.
	 */
	@Transactional
	public ReviewReportResponse report(Long userId, Long reviewId, ReportReviewRequest request) {
		ReviewEntity review = reviewRepository.findByIdForUpdate(reviewId)
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "REVIEW_NOT_FOUND", "Review not found"));
		if (review.getUser().getId().equals(userId)) {
			throw new V1ApiException(HttpStatus.BAD_REQUEST, "CANNOT_REPORT_OWN_REVIEW", "Cannot report own review");
		}
		var existing = reviewReportRepository.findByReviewIdAndReporterId(reviewId, userId);
		if (existing.isPresent()) {
			return new ReviewReportResponse(existing.get().getId(), isHidden(reviewId));
		}
		UserEntity reporter = userRepository.findById(userId)
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		ReviewReportEntity report = reviewReportRepository.save(ReviewReportEntity.create(
				review,
				reporter,
				ReviewReportReason.valueOf(request.reason()),
				request.detail()));
		boolean hidden = isHidden(reviewId);
		log.info("review_reported review={} reporter={} report={} reason={} hidden={}",
				reviewId, userId, report.getId(), report.getReason(), hidden);
		return new ReviewReportResponse(report.getId(), hidden);
	}

	private boolean isHidden(Long reviewId) {
		return reviewReportRepository.countByReviewId(reviewId) >= ReviewReportEntity.HIDE_THRESHOLD;
	}
}
