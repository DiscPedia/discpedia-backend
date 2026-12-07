package com.discpedia.repository;

import com.discpedia.entity.ReviewEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {

	String VISIBLE_TO_VIEWER = """
			 and not exists (
				select 1 from ReviewReportEntity mine where mine.review = r and mine.reporter.id = :viewerId)
			 and (select count(report) from ReviewReportEntity report where report.review = r) < :hideThreshold
			""";

	/**
	 * 공개 리뷰 목록. 조회자가 신고한 리뷰와 신고 수가 {@code hideThreshold} 이상인(블라인드) 리뷰를 제외한다.
	 */
	@Query(value = "select r from ReviewEntity r join fetch r.user where r.aladinItemId = :aladinItemId"
			+ VISIBLE_TO_VIEWER,
			countQuery = "select count(r) from ReviewEntity r where r.aladinItemId = :aladinItemId" + VISIBLE_TO_VIEWER)
	Page<ReviewEntity> findVisibleByAladinItemIdWithUser(
			@Param("aladinItemId") Long aladinItemId,
			@Param("viewerId") Long viewerId,
			@Param("hideThreshold") long hideThreshold,
			Pageable pageable);

	/**
	 * 음반 상세 리뷰 요약용. 공개 리뷰 목록과 같은 기준으로 신고·블라인드 리뷰를 제외한다.
	 */
	@Query("select r from ReviewEntity r where r.aladinItemId = :aladinItemId" + VISIBLE_TO_VIEWER)
	List<ReviewEntity> findVisibleByAladinItemId(
			@Param("aladinItemId") Long aladinItemId,
			@Param("viewerId") Long viewerId,
			@Param("hideThreshold") long hideThreshold);

	@Query("select r from ReviewEntity r where r.user.id = :userId")
	Page<ReviewEntity> findByUserId(@Param("userId") Long userId, Pageable pageable);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from ReviewEntity r where r.id = :reviewId")
	Optional<ReviewEntity> findByIdForUpdate(@Param("reviewId") Long reviewId);

	Optional<ReviewEntity> findFirstByAladinItemIdOrderByIdAsc(Long aladinItemId);

	Optional<ReviewEntity> findByUserIdAndAladinItemId(Long userId, Long aladinItemId);

	boolean existsByUserIdAndAladinItemId(Long userId, Long aladinItemId);

	List<ReviewEntity> findByUserIdAndRatingGreaterThanEqual(long userId, double rating, Pageable pageable);

	long countByUserId(Long userId);

	@Query("select avg(r.rating) from ReviewEntity r where r.aladinItemId = :aladinItemId")
	Double averageRatingByAladinItemId(@Param("aladinItemId") Long aladinItemId);

	long countByAladinItemId(Long aladinItemId);

	@Query("select r from ReviewEntity r join fetch r.user order by r.likeCount desc, r.createdAt desc")
	List<ReviewEntity> findTrending(Pageable pageable);

	@Modifying
	@Query("""
			update ReviewEntity r set r.likeCount = r.likeCount - 1
			where r.likeCount > 0 and r.user.id <> :userId
				and r.id in (select l.id.reviewId from ReviewLikeEntity l where l.id.userId = :userId and l.active = true)
			""")
	int decrementLikeCountsLikedBy(@Param("userId") long userId);

	@Modifying
	@Query("delete from ReviewEntity r where r.user.id = :userId")
	int deleteAllForUser(@Param("userId") long userId);
}
