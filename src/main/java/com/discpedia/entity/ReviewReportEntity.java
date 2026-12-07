package com.discpedia.entity;

import com.discpedia.dto.v1.ApiEnums.ReviewReportReason;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 음반 리뷰 신고. 한 사용자는 같은 리뷰를 한 번만 신고할 수 있다.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
		name = "review_reports",
		uniqueConstraints = @UniqueConstraint(
				name = "uk_review_reports_review_reporter",
				columnNames = {"review_id", "reporter_user_id"}))
public class ReviewReportEntity {

	/**
	 * 서로 다른 사용자의 신고가 이 수 이상 쌓이면 리뷰를 모든 사용자의 공개 리뷰 목록에서 숨긴다(블라인드).
	 */
	public static final long HIDE_THRESHOLD = 3;

	public static final int DETAIL_MAX_LENGTH = 500;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "review_id", nullable = false)
	private ReviewEntity review;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "reporter_user_id", nullable = false)
	private UserEntity reporter;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private ReviewReportReason reason;

	@Column(length = DETAIL_MAX_LENGTH)
	private String detail;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	private ReviewReportEntity(ReviewEntity review, UserEntity reporter, ReviewReportReason reason, String detail) {
		this.review = review;
		this.reporter = reporter;
		this.reason = reason;
		this.detail = detail;
		this.createdAt = Instant.now();
	}

	public static ReviewReportEntity create(
			ReviewEntity review,
			UserEntity reporter,
			ReviewReportReason reason,
			String detail) {
		return new ReviewReportEntity(review, reporter, reason, detail);
	}
}
