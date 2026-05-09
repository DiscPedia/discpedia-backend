package com.discpedia.service.v1;

import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationReadResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationResponse;
import com.discpedia.entity.NotificationEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.NotificationRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1NotificationService {

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	private final NotificationRepository notificationRepository;

	@Transactional(readOnly = true)
	public PageResponse<NotificationResponse> notifications(Long userId, boolean unreadOnly, int page, int size) {
		var pageable = V1PageSupport.pageRequest(page, size, "createdAt,desc");
		return V1PageSupport.toResponse(
				unreadOnly
						? notificationRepository.findByUserIdAndReadFalse(userId, pageable)
						: notificationRepository.findByUserId(userId, pageable),
				V1NotificationService::toResponse);
	}

	@Transactional
	public NotificationReadResponse markAsRead(Long userId, Long notificationId) {
		NotificationEntity notification = notificationRepository.findByIdAndUserId(notificationId, userId)
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND", "Notification not found"));
		notification.markAsRead();
		return new NotificationReadResponse(notification.getId(), notification.isRead());
	}

	private static NotificationResponse toResponse(NotificationEntity notification) {
		return new NotificationResponse(
				notification.getId(),
				notification.getType(),
				notification.getTitle(),
				notification.getBody(),
				notification.getTargetType(),
				notification.getTargetId(),
				notification.isRead(),
				LocalDateTime.ofInstant(notification.getCreatedAt(), SEOUL));
	}
}
