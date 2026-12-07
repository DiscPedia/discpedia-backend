package com.discpedia.repository;

import com.discpedia.entity.NotificationSettingsEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationSettingsRepository extends JpaRepository<NotificationSettingsEntity, Long> {

	@Modifying
	@Query("delete from NotificationSettingsEntity s where s.userId = :userId")
	int deleteAllForUser(@Param("userId") long userId);
}
