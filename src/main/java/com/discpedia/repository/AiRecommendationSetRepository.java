package com.discpedia.repository;

import com.discpedia.entity.AiRecommendationSetEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AiRecommendationSetRepository extends JpaRepository<AiRecommendationSetEntity, Long> {

	Optional<AiRecommendationSetEntity> findByUserIdAndWeekStart(long userId, LocalDate weekStart);

	Optional<AiRecommendationSetEntity> findFirstByUserIdAndWeekStartLessThanEqualOrderByWeekStartDesc(
			long userId, LocalDate weekStart);

	@Query("""
			select r.user.id from AiRecommendationSetEntity r
			where r.weekStart = :weekStart and r.user.id > :afterUserId
			order by r.user.id
			""")
	List<Long> findUserIdsForWeek(@Param("weekStart") LocalDate weekStart, @Param("afterUserId") long afterUserId,
			Pageable page);

	@Modifying
	@Query("delete from AiRecommendationSetEntity s where s.user.id = :userId")
	int deleteAllForUser(@Param("userId") long userId);
}
