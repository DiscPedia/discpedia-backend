package com.discpedia.repository;

import com.discpedia.entity.PriceAlertEntity;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
