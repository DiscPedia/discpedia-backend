package com.discpedia.repository;

import com.discpedia.entity.AiRecommendationItemEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AiRecommendationItemRepository extends JpaRepository<AiRecommendationItemEntity, Long> {

	List<AiRecommendationItemEntity> findByRecommendationSetIdOrderByPosition(long setId);

	boolean existsByRecommendationSetUserIdAndAlbumId(long userId, long albumId);

	@Modifying
	@Query("delete from AiRecommendationItemEntity i where i.recommendationSet.id = :setId")
	void deleteForSet(@Param("setId") long setId);

	@Modifying
	@Query("""
			delete from AiRecommendationItemEntity i
			where i.recommendationSet.id in (select s.id from AiRecommendationSetEntity s where s.user.id = :userId)
			""")
	int deleteAllForUser(@Param("userId") long userId);
}
