package com.discpedia.repository;

import com.discpedia.entity.ReviewLikeEntity;
import com.discpedia.entity.ReviewLikeId;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewLikeRepository extends JpaRepository<ReviewLikeEntity, ReviewLikeId> {

	@Query("select l.review.id from ReviewLikeEntity l where l.user.id = :userId and l.active = true and l.review.id in :reviewIds")
	List<Long> findLikedReviewIds(@Param("userId") Long userId, @Param("reviewIds") Collection<Long> reviewIds);

	@Modifying
	@Query("update ReviewLikeEntity l set l.active = false where l.user.id = :userId and l.review.id = :reviewId and l.active = true")
	int deactivate(@Param("userId") Long userId, @Param("reviewId") Long reviewId);

	@Modifying
	@Query("delete from ReviewLikeEntity l where l.review.id = :reviewId")
	void deleteForReview(@Param("reviewId") Long reviewId);

	@Modifying
	@Query("""
			delete from ReviewLikeEntity l
			where l.id.userId = :userId
				or l.id.reviewId in (select r.id from ReviewEntity r where r.user.id = :userId)
			""")
	int deleteAllForUser(@Param("userId") long userId);
}
