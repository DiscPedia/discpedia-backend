package com.discpedia.repository;

import com.discpedia.entity.NotificationEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {

	Page<NotificationEntity> findByUserId(Long userId, Pageable pageable);

	Page<NotificationEntity> findByUserIdAndReadFalse(Long userId, Pageable pageable);

	Optional<NotificationEntity> findByIdAndUserId(Long id, Long userId);
}
