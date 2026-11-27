package com.discpedia.repository;

import com.discpedia.entity.AiRecommendationFeedbackEntity;
import com.discpedia.entity.AiRecommendationFeedbackId;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AiRecommendationFeedbackRepository
		extends JpaRepository<AiRecommendationFeedbackEntity, AiRecommendationFeedbackId> {

	@Query("select f.id.albumId from AiRecommendationFeedbackEntity f where f.user.id = :userId")
	Set<Long> findDismissedAlbumIds(@Param("userId") long userId);
}
