package com.discpedia.dto.v1;

import com.discpedia.dto.v1.P2ApiEnums.NotificationType;
import com.discpedia.dto.v1.P2ApiEnums.PreorderReminderTiming;
import com.discpedia.dto.v1.P2ApiEnums.PushPlatform;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class V1NotificationDtos {

	private V1NotificationDtos() {
	}

	@Schema(name = "P2NotificationSettings", description = "[2학기 구현 범위: 구현 전] 알림 수신 설정")
	public record NotificationSettingsResponse(
			boolean notificationsEnabled,
			boolean pushEnabled,
			boolean artistNewReleaseEnabled,
			boolean preorderReminderEnabled,
			List<PreorderReminderTiming> preorderReminderTimings,
			boolean priceAlertEnabled,
			OffsetDateTime updatedAt) {
	}

	@Schema(name = "P2UpdateNotificationSettingsRequest", description = "보낸 필드만 변경 예정")
	public record UpdateNotificationSettingsRequest(
			Boolean notificationsEnabled,
			Boolean pushEnabled,
			Boolean artistNewReleaseEnabled,
			Boolean preorderReminderEnabled,
			List<PreorderReminderTiming> preorderReminderTimings,
			Boolean priceAlertEnabled) {
	}

	@Schema(name = "P2RegisterPushDeviceRequest")
	public record RegisterPushDeviceRequest(
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID installationId,
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED) PushPlatform platform,
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "provider 발급 토큰. 응답에 반환하지 않음",
					example = "provider-issued-push-token") String token,
			@Schema(example = "2.0.0") String appVersion) {
	}

	@Schema(name = "P2PushDevice")
	public record PushDeviceResponse(
			@Schema(example = "21") long deviceId,
			UUID installationId,
			PushPlatform platform,
			boolean active,
			OffsetDateTime updatedAt) {
	}

	@Schema(name = "P2NotificationAction")
	public record NotificationActionResponse(
			@Schema(example = "ALBUM_DETAIL") String type,
			@Schema(example = "393132321") String targetId,
			@Schema(example = "discpedia://albums/393132321") String deepLink) {
	}

	@Schema(name = "P2Notification")
	public record NotificationResponse(
			@Schema(example = "501") long notificationId,
			NotificationType type,
			@Schema(example = "관심 아티스트의 신보가 등록됐어요") String title,
			@Schema(example = "한로로의 새 음반을 확인해 보세요.") String body,
			@Schema(nullable = true) String imageUrl,
			NotificationActionResponse action,
			boolean read,
			@Schema(nullable = true) OffsetDateTime readAt,
			OffsetDateTime createdAt) {
	}

	@Schema(name = "P2NotificationPage", description = "기존 페이지 구조에 전체 읽지 않은 알림 수 추가")
	public record NotificationPageResponse(
			List<NotificationResponse> items,
			int page,
			int size,
			long totalItems,
			int totalPages,
			boolean hasNext,
			@Schema(description = "목록 필터와 관계없는 전체 읽지 않은 알림 수") long unreadCount) {
	}

	@Schema(name = "P2UnreadNotificationCount")
	public record UnreadNotificationCountResponse(long unreadCount) {
	}

	@Schema(name = "P2NotificationRead")
	public record NotificationReadResponse(long notificationId, boolean read, OffsetDateTime readAt) {
	}

	@Schema(name = "P2NotificationReadAll")
	public record NotificationReadAllResponse(long updatedCount, OffsetDateTime readAt) {
	}
}
