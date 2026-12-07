package com.discpedia.repository;

import com.discpedia.entity.PriceAlertEntity;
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

public interface PriceAlertRepository extends JpaRepository<PriceAlertEntity, Long> {

	@Query("""
			select a from PriceAlertEntity a where a.user.id = :userId
			and (:active is null or a.active = :active)
			""")
	Page<PriceAlertEntity> findForUser(@Param("userId") long userId, @Param("active") Boolean active, Pageable pageable);

	@Query("select distinct a.albumId from PriceAlertEntity a where a.active = true")
	List<Long> findActiveAlbumIds();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from PriceAlertEntity a where a.id = :id")
	Optional<PriceAlertEntity> findLockedById(@Param("id") long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from PriceAlertEntity a where a.albumId = :albumId and a.active = true order by a.user.id, a.id")
	List<PriceAlertEntity> findActiveForUpdate(@Param("albumId") long albumId);

	@Modifying
	@Query("delete from PriceAlertEntity a where a.user.id = :userId")
	int deleteAllForUser(@Param("userId") long userId);
}
