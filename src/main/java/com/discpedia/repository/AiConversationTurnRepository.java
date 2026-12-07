package com.discpedia.repository;

import com.discpedia.entity.AiConversationTurnEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AiConversationTurnRepository extends JpaRepository<AiConversationTurnEntity, Long> {

	Optional<AiConversationTurnEntity> findByConversationIdAndClientMessageId(UUID id, UUID clientMessageId);

	Optional<AiConversationTurnEntity> findByConversationIdAndTurnNumber(UUID id, int turnNumber);

	List<AiConversationTurnEntity> findByConversationIdAndTurnNumberBetweenOrderByTurnNumberAsc(
			UUID id, int firstTurn, int lastTurn);

	Page<AiConversationTurnEntity> findByConversationIdOrderByTurnNumberDesc(UUID id, Pageable pageable);

	@Query("""
			select t from AiConversationTurnEntity t
			where t.conversation.id = :id and t.turnNumber <= :lastTurn
				and locate(:term, lower(replace(cast(t.responseJson as string), ' ', ''))) > 0
			order by t.turnNumber desc
			""")
	List<AiConversationTurnEntity> searchRecommendationTurns(@Param("id") UUID id, @Param("lastTurn") int lastTurn,
			@Param("term") String term, Pageable page);

	@Modifying
	@Query("""
			delete from AiConversationTurnEntity t
			where t.conversation.id in (select c.id from AiConversationEntity c where c.user.id = :userId)
			""")
	int deleteAllForUser(@Param("userId") long userId);
}
