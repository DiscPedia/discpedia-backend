package com.discpedia.repository;

import com.discpedia.entity.AiConversationEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AiConversationRepository extends JpaRepository<AiConversationEntity, UUID> {

	Optional<AiConversationEntity> findByIdAndUserId(UUID id, long userId);

	Page<AiConversationEntity> findByUserIdOrderByUpdatedAtDescIdDesc(long userId, Pageable pageable);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from AiConversationEntity c where c.id = :id and c.user.id = :userId")
	Optional<AiConversationEntity> findLockedByIdAndUserId(@Param("id") UUID id, @Param("userId") long userId);

	@Modifying
	@Query("delete from AiConversationEntity c where c.user.id = :userId")
	int deleteAllForUser(@Param("userId") long userId);
}
