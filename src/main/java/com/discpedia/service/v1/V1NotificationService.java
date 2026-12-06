package com.discpedia.service.v1;

import com.discpedia.dto.v1.P2ApiEnums.NotificationReadFilter;
import com.discpedia.dto.v1.P2ApiEnums.NotificationType;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationActionResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationPageResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationReadAllResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationReadResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationSettingsResponse;
import com.discpedia.dto.v1.V1NotificationDtos.UnreadNotificationCountResponse;
import com.discpedia.dto.v1.V1NotificationDtos.UpdateNotificationSettingsRequest;
import com.discpedia.entity.NotificationEntity;
import com.discpedia.entity.NotificationSettingsEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.NotificationRepository;
import com.discpedia.repository.NotificationSettingsRepository;
import com.discpedia.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class V1NotificationService {

	private static final Sort INBOX_ORDER = Sort.by(Sort.Direction.DESC, "publishedAt", "id");

	private final NotificationRepository notifications;
	private final NotificationSettingsRepository settings;
	private final UserRepository users;
	private final Clock clock;

	@Transactional(readOnly = true)
	public NotificationSettingsResponse settings(long userId) {
		var user = users.findById(userId).orElseThrow(V1NotificationService::userNotFound);
		return toSettings(settings.findById(userId).orElseGet(() -> NotificationSettingsEntity.defaults(user)));
	}

	@Transactional
	public NotificationSettingsResponse updateSettings(long userId, UpdateNotificationSettingsRequest request) {
		var user = users.findLockedById(userId).orElseThrow(V1NotificationService::userNotFound);
		var existing = settings.findById(userId).orElseGet(() -> NotificationSettingsEntity.defaults(user));
		if (request.notificationsEnabled() == null && request.artistNewReleaseEnabled() == null
				&& request.preorderReminderEnabled() == null && request.pushEnabled() == null
				&& request.priceAlertEnabled() == null && request.reviewLikeEnabled() == null) {
			return toSettings(existing);
		}
		existing.update(request.notificationsEnabled(), request.artistNewReleaseEnabled(), request.preorderReminderEnabled(),
				request.pushEnabled(), request.priceAlertEnabled(), request.reviewLikeEnabled(), now());
		settings.save(existing);
		cancelDisabledNotifications(userId, existing);
		return toSettings(existing);
	}

	private void cancelDisabledNotifications(long userId, NotificationSettingsEntity configuration) {
		if (!configuration.isNotificationsEnabled()) {
			notifications.deletePending(userId, null);
			return;
		}
		if (!configuration.isArtistNewReleaseEnabled()) {
			notifications.deletePending(userId, NotificationType.ARTIST_NEW_RELEASE);
		}
		if (!configuration.isPreorderReminderEnabled()) {
			notifications.deletePending(userId, NotificationType.PREORDER_REMINDER);
		}
	}

	@Transactional(readOnly = true)
	public NotificationPageResponse inbox(long userId, NotificationType type, NotificationReadFilter filter,
			int page, int size) {
		Boolean read = switch (filter) {
			case ALL -> null;
			case READ -> true;
			case UNREAD -> false;
		};
		var pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), INBOX_ORDER);
		var result = notifications.findInbox(userId, type, read, pageable);
		return new NotificationPageResponse(result.getContent().stream().map(V1NotificationService::toNotification).toList(),
				result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(), result.hasNext(),
				notifications.countByUserIdAndPublishedAtIsNotNullAndReadAtIsNull(userId));
	}

	@Transactional(readOnly = true)
	public UnreadNotificationCountResponse unreadCount(long userId) {
		return new UnreadNotificationCountResponse(notifications.countByUserIdAndPublishedAtIsNotNullAndReadAtIsNull(userId));
	}

	@Transactional
	public NotificationReadResponse markRead(long userId, long notificationId) {
		var notification = notifications.findByIdAndUserIdAndPublishedAtIsNotNull(notificationId, userId)
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND", "Notification not found"));
		notification.markRead(now());
		return new NotificationReadResponse(notificationId, true, utc(notification.getReadAt()));
	}

	@Transactional
	public NotificationReadAllResponse markAllRead(long userId) {
		Instant now = now();
		return new NotificationReadAllResponse(notifications.markAllRead(userId, now), utc(now));
	}

	private Instant now() {
		return clock.instant().truncatedTo(ChronoUnit.MILLIS);
	}

	private static NotificationSettingsResponse toSettings(NotificationSettingsEntity settings) {
		return new NotificationSettingsResponse(settings.isNotificationsEnabled(), settings.isPushEnabled(),
				settings.isArtistNewReleaseEnabled(), settings.isPreorderReminderEnabled(), settings.isPriceAlertEnabled(),
				settings.isReviewLikeEnabled(), utc(settings.getUpdatedAt()));
	}

	private static NotificationResponse toNotification(NotificationEntity notification) {
		String albumId = Long.toString(notification.getAlbumId());
		var action = new NotificationActionResponse("ALBUM_DETAIL", albumId, notification.deepLink());
		var readAt = utc(notification.getReadAt());
		return new NotificationResponse(notification.getId(), notification.getType(), notification.getTitle(),
				notification.getBody(), notification.getImageUrl(), action, readAt != null, readAt,
				utc(notification.getPublishedAt()));
	}

	private static OffsetDateTime utc(Instant instant) {
		return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
	}

	private static V1ApiException userNotFound() {
		return new V1ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found");
	}
}
