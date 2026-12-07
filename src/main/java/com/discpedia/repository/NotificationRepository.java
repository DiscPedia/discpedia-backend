package com.discpedia.repository;

import com.discpedia.dto.v1.P2ApiEnums.NotificationType;
import com.discpedia.entity.NotificationEntity;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {

	@Query("""
			select n from NotificationEntity n
			where n.user.id = :userId and n.publishedAt is not null
				and (:type is null or n.type = :type)
				and (:read is null or (:read = true and n.readAt is not null)
					or (:read = false and n.readAt is null))
			""")
	Page<NotificationEntity> findInbox(@Param("userId") long userId, @Param("type") NotificationType type,
			@Param("read") Boolean read, Pageable pageable);

	long countByUserIdAndPublishedAtIsNotNullAndReadAtIsNull(long userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<NotificationEntity> findByIdAndUserIdAndPublishedAtIsNotNull(long id, long userId);

	@Query("""
			select n.albumId from NotificationEntity n
			where n.user.id = :userId and n.type = :type and n.albumId in :albumIds
			""")
	List<Long> findScheduledAlbumIds(@Param("userId") long userId, @Param("type") NotificationType type,
			@Param("albumIds") Collection<Long> albumIds);

	@Modifying
	@Query("""
			delete from NotificationEntity n where n.user.id = :userId and n.publishedAt is null
				and (:type is null or n.type = :type)
			""")
	void deletePending(@Param("userId") long userId, @Param("type") NotificationType type);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select n from NotificationEntity n where n.publishedAt is null and n.scheduledAt <= :now
			order by n.id
			""")
	List<NotificationEntity> findDueForPublication(@Param("now") Instant now);

	@Modifying
	@Query("""
			update NotificationEntity n set n.readAt = :now
			where n.user.id = :userId and n.publishedAt is not null and n.readAt is null
			""")
	int markAllRead(@Param("userId") long userId, @Param("now") Instant now);

	@Modifying
	@Query("""
			delete from NotificationEntity n
			where n.user.id = :userId or (n.type = :likeType and n.eventKey like :likeEventKeyPattern)
			""")
	int deleteAllForUser(@Param("userId") long userId, @Param("likeType") NotificationType likeType,
			@Param("likeEventKeyPattern") String likeEventKeyPattern);
}
