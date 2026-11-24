package com.discpedia.repository;

import com.discpedia.entity.NotificationSettingsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationSettingsRepository extends JpaRepository<NotificationSettingsEntity, Long> {
}
