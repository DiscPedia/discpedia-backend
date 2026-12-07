package com.discpedia.repository;

import com.discpedia.entity.PushDeviceEntity;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PushDeviceRepository extends JpaRepository<PushDeviceEntity, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<PushDeviceEntity> findByUserIdAndInstallationId(long userId, String installationId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<PushDeviceEntity> findByIdAndUserId(long id, long userId);

	@Query("select d.id from PushDeviceEntity d where d.tokenHash = :tokenHash")
	Optional<Long> findDeviceIdByTokenHash(@Param("tokenHash") String tokenHash);

	@Query("""
			select d from PushDeviceEntity d where d.user.id in :userIds and d.tokenHash is not null
				and exists (select s from NotificationSettingsEntity s
					where s.userId = d.user.id and s.notificationsEnabled = true and s.pushEnabled = true)
			""")
	List<PushDeviceEntity> findPushEnabledDevices(@Param("userIds") Collection<Long> userIds);

	@Modifying
	@Query("""
			update PushDeviceEntity d set d.token = null, d.tokenHash = null, d.updatedAt = :now
			where d.id = :deviceId and d.tokenHash = :tokenHash
			""")
	int deactivateToken(@Param("deviceId") long deviceId, @Param("tokenHash") String tokenHash, @Param("now") Instant now);

	@Modifying
	@Query("delete from PushDeviceEntity d where d.user.id = :userId")
	int deleteAllForUser(@Param("userId") long userId);
}
