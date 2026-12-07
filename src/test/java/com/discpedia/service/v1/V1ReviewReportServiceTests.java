package com.discpedia.service.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.discpedia.dto.v1.ApiEnums.ReviewReportReason;
import com.discpedia.dto.v1.V1ReviewDtos.ReportReviewRequest;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.entity.ReviewReportEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.ReviewReportRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

@DataJpaTest
@Import(V1ReviewReportService.class)
class V1ReviewReportServiceTests {

	private static final long ALBUM_ID = 700L;

	@Autowired
	private V1ReviewReportService reviewReportService;
	@Autowired
	private EntityManager entityManager;
	@Autowired
	private UserRepository users;
	@Autowired
	private ReviewRepository reviews;
	@Autowired
	private ReviewReportRepository reports;

	@Test
	void savesReportWithNormalizedDetail() {
		UserEntity author = user("author");
		UserEntity reporter = user("reporter");
		ReviewEntity review = reviews.save(review(author));

		var response = reviewReportService.report(reporter.getId(), review.getId(),
				new ReportReviewRequest("ABUSE", "  욕설이 포함되어 있어요  "));
		entityManager.flush();
		entityManager.clear();

		ReviewReportEntity saved = reports.findById(response.reportId()).orElseThrow();
		assertThat(response.hidden()).isFalse();
		assertThat(saved.getReason()).isEqualTo(ReviewReportReason.ABUSE);
		assertThat(saved.getDetail()).isEqualTo("욕설이 포함되어 있어요");
		assertThat(saved.getReview().getId()).isEqualTo(review.getId());
		assertThat(saved.getReporter().getId()).isEqualTo(reporter.getId());
		assertThat(saved.getCreatedAt()).isNotNull();
	}

	@Test
	void blankDetailIsStoredAsNull() {
		assertThat(new ReportReviewRequest("SPAM", "   ").detail()).isNull();
		assertThat(new ReportReviewRequest("SPAM", null).detail()).isNull();
	}

	@Test
	void duplicateReportReturnsExistingReportWithoutDoubleCounting() {
		UserEntity author = user("dup-author");
		UserEntity reporter = user("dup-reporter");
		ReviewEntity review = reviews.save(review(author));

		var first = reviewReportService.report(reporter.getId(), review.getId(), new ReportReviewRequest("SPAM", null));
		var second = reviewReportService.report(reporter.getId(), review.getId(),
				new ReportReviewRequest("OTHER", "다른 사유"));

		assertThat(second.reportId()).isEqualTo(first.reportId());
		assertThat(reports.countByReviewId(review.getId())).isEqualTo(1);
		assertThat(reports.findById(first.reportId()).orElseThrow().getReason()).isEqualTo(ReviewReportReason.SPAM);
	}

	@Test
	void rejectsReportingOwnReview() {
		UserEntity author = user("own-author");
		ReviewEntity review = reviews.save(review(author));

		assertThatThrownBy(() -> reviewReportService.report(author.getId(), review.getId(),
				new ReportReviewRequest("SPAM", null)))
				.isInstanceOfSatisfying(V1ApiException.class, ex -> {
					assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
					assertThat(ex.getErrorCode()).isEqualTo("CANNOT_REPORT_OWN_REVIEW");
				});
		assertThat(reports.count()).isZero();
	}

	@Test
	void rejectsMissingReview() {
		UserEntity reporter = user("missing-reporter");

		assertThatThrownBy(() -> reviewReportService.report(reporter.getId(), 999_999L,
				new ReportReviewRequest("SPAM", null)))
				.isInstanceOfSatisfying(V1ApiException.class, ex -> {
					assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
					assertThat(ex.getErrorCode()).isEqualTo("REVIEW_NOT_FOUND");
				});
	}

	@Test
	void reviewIsHiddenFromReporterImmediatelyAndFromEveryoneAtThreshold() {
		UserEntity author = user("threshold-author");
		UserEntity first = user("threshold-1");
		UserEntity second = user("threshold-2");
		UserEntity third = user("threshold-3");
		UserEntity bystander = user("threshold-bystander");
		ReviewEntity review = reviews.save(review(author));

		assertThat(reviewReportService.report(first.getId(), review.getId(), new ReportReviewRequest("SPAM", null))
				.hidden()).isFalse();
		assertThat(visibleReviewIds(first)).isEmpty();
		assertThat(visibleReviewIds(bystander)).containsExactly(review.getId());
		assertThat(reviews.findVisibleByAladinItemId(ALBUM_ID, first.getId(), ReviewReportEntity.HIDE_THRESHOLD))
				.isEmpty();

		assertThat(reviewReportService.report(second.getId(), review.getId(), new ReportReviewRequest("ABUSE", null))
				.hidden()).isFalse();
		assertThat(visibleReviewIds(bystander)).containsExactly(review.getId());

		assertThat(reviewReportService.report(third.getId(), review.getId(), new ReportReviewRequest("OTHER", null))
				.hidden()).isTrue();
		assertThat(visibleReviewIds(bystander)).isEmpty();
		assertThat(visibleReviewIds(author)).isEmpty();
		assertThat(reviews.findVisibleByAladinItemId(ALBUM_ID, bystander.getId(), ReviewReportEntity.HIDE_THRESHOLD))
				.isEmpty();
		assertThat(reviews.findByUserId(author.getId(), PageRequest.of(0, 10)).getContent())
				.extracting(ReviewEntity::getId)
				.containsExactly(review.getId());

		assertThat(reviewReportService.report(first.getId(), review.getId(), new ReportReviewRequest("SPAM", null))
				.hidden()).isTrue();
		assertThat(reports.countByReviewId(review.getId())).isEqualTo(3);
	}

	private List<Long> visibleReviewIds(UserEntity viewer) {
		return reviews.findVisibleByAladinItemIdWithUser(
						ALBUM_ID, viewer.getId(), ReviewReportEntity.HIDE_THRESHOLD, PageRequest.of(0, 10))
				.getContent()
				.stream()
				.map(ReviewEntity::getId)
				.toList();
	}

	private UserEntity user(String providerId) {
		return users.save(UserEntity.oauth("kakao", "report-" + providerId, null, providerId, null));
	}

	private static ReviewEntity review(UserEntity user) {
		return ReviewEntity.create(user, ALBUM_ID, "Album", "Artist", null, 4.0, "리뷰 내용");
	}
}
