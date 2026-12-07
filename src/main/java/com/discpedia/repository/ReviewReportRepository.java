package com.discpedia.repository;

import com.discpedia.entity.ReviewReportEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewReportRepository extends JpaRepository<ReviewReportEntity, Long> {

	@Query("select r from ReviewReportEntity r where r.review.id = :reviewId and r.reporter.id = :reporterId")
	Optional<ReviewReportEntity> findByReviewIdAndReporterId(
			@Param("reviewId") Long reviewId,
			@Param("reporterId") Long reporterId);

	@Query("select count(r) from ReviewReportEntity r where r.review.id = :reviewId")
	long countByReviewId(@Param("reviewId") Long reviewId);

	/**
	 * 주어진 리뷰 중 신고 수가 {@code hideThreshold} 이상이라 공개 목록에서 숨겨진 리뷰 ID.
	 */
	@Query("""
			select r.review.id from ReviewReportEntity r
			where r.review.id in :reviewIds
			group by r.review.id
			having count(r) >= :hideThreshold
			""")
	List<Long> findHiddenReviewIds(
			@Param("reviewIds") Collection<Long> reviewIds,
			@Param("hideThreshold") long hideThreshold);

	@Modifying
	@Query("delete from ReviewReportEntity r where r.review.id = :reviewId")
	int deleteForReview(@Param("reviewId") Long reviewId);

	/**
	 * 회원 탈퇴 시 내가 한 신고와 내 리뷰에 달린 신고를 함께 지운다. 리뷰 삭제보다 먼저 호출해야 한다.
	 */
	@Modifying
	@Query("""
			delete from ReviewReportEntity r
			where r.reporter.id = :userId
				or r.review.id in (select rv.id from ReviewEntity rv where rv.user.id = :userId)
			""")
	int deleteAllForUser(@Param("userId") long userId);
}
