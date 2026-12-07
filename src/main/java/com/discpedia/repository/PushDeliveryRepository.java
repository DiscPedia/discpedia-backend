package com.discpedia.repository;

import com.discpedia.dto.v1.P2ApiEnums.NotificationType;
import com.discpedia.entity.PushDeliveryEntity;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PushDeliveryRepository extends JpaRepository<PushDeliveryEntity, Long> {

	@Query("""
			select p.id from PushDeliveryEntity p where p.completedAt is null and p.nextAttemptAt <= :now
			order by p.nextAttemptAt, p.id
			""")
	List<Long> findDueIds(@Param("now") Instant now, Pageable page);

	@Modifying
	@Query("""
			update PushDeliveryEntity p set p.nextAttemptAt = :leaseUntil, p.attemptCount = p.attemptCount + 1
			where p.id = :id and p.completedAt is null and p.nextAttemptAt <= :now
			""")
	int claim(@Param("id") long id, @Param("now") Instant now, @Param("leaseUntil") Instant leaseUntil);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from PushDeliveryEntity p where p.id = :id")
	Optional<PushDeliveryEntity> findLockedById(@Param("id") long id);

	@Modifying
	@Query("""
			delete from PushDeliveryEntity p
			where p.device.id in (select d.id from PushDeviceEntity d where d.user.id = :userId)
				or p.notification.id in (select n.id from NotificationEntity n where n.user.id = :userId
					or (n.type = :likeType and n.eventKey like :likeEventKeyPattern))
			""")
	int deleteAllForUser(@Param("userId") long userId, @Param("likeType") NotificationType likeType,
			@Param("likeEventKeyPattern") String likeEventKeyPattern);
}
