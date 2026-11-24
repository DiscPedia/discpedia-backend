package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.P2ApiEnums.NotificationReadFilter;
import com.discpedia.dto.v1.P2ApiEnums.NotificationType;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationPageResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationReadAllResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationReadResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationSettingsResponse;
import com.discpedia.dto.v1.V1NotificationDtos.PushDeviceResponse;
import com.discpedia.dto.v1.V1NotificationDtos.RegisterPushDeviceRequest;
import com.discpedia.dto.v1.V1NotificationDtos.UnreadNotificationCountResponse;
import com.discpedia.dto.v1.V1NotificationDtos.UpdateNotificationSettingsRequest;
import com.discpedia.service.notification.PushDeviceService;
import com.discpedia.service.v1.V1NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "V1 P2 Notifications", description = "신보·예약판매 인앱 알림 및 수신 설정")
@SecurityRequirement(name = "bearerAuth")
public class V1NotificationController {

	private final V1NotificationService notificationService;
	private final PushDeviceService pushDevices;

	@GetMapping("/me/notification-settings")
	@Operation(summary = "내 알림 설정 조회")
	public ApiResponse<NotificationSettingsResponse> settings(@AuthenticationPrincipal Jwt jwt) {
		return ApiResponse.ok("Notification settings retrieved", notificationService.settings(userId(jwt)));
	}

	@PatchMapping("/me/notification-settings")
	@Operation(summary = "내 알림 설정 변경", description = "보낸 필드만 변경합니다.")
	public ApiResponse<NotificationSettingsResponse> updateSettings(
			@AuthenticationPrincipal Jwt jwt, @RequestBody UpdateNotificationSettingsRequest request) {
		return ApiResponse.ok("Notification settings updated", notificationService.updateSettings(userId(jwt), request));
	}

	@PostMapping("/me/push-devices")
	@Operation(summary = "FCM 기기 등록·토큰 갱신")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "새 기기 등록", useReturnTypeSchema = true)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "기기 등록 갱신", useReturnTypeSchema = true)
	public ResponseEntity<ApiResponse<PushDeviceResponse>> registerPushDevice(
			@AuthenticationPrincipal Jwt jwt, @RequestBody RegisterPushDeviceRequest request) {
		var registration = pushDevices.register(userId(jwt), request);
		var response = ApiResponse.ok("Push device registered", registration.device());
		return ResponseEntity.status(registration.created() ? HttpStatus.CREATED : HttpStatus.OK).body(response);
	}

	@DeleteMapping("/me/push-devices/{deviceId}")
	@Operation(summary = "푸시 기기 해제")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "기기 해제 완료", useReturnTypeSchema = true)
	public ApiResponse<Void> removePushDevice(@AuthenticationPrincipal Jwt jwt, @PathVariable long deviceId) {
		pushDevices.deactivate(userId(jwt), deviceId);
		return ApiResponse.ok("Push device removed", null);
	}

	@GetMapping("/notifications")
	@Operation(summary = "내 알림 목록 조회", description = "발행 시각 내림차순으로 조회합니다.")
	public ApiResponse<NotificationPageResponse> notifications(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(required = false) NotificationType type,
			@RequestParam(defaultValue = "ALL") NotificationReadFilter read,
			@RequestParam(defaultValue = "0") @Schema(minimum = "0") int page,
			@RequestParam(defaultValue = "20") @Schema(minimum = "1", maximum = "100") int size) {
		return ApiResponse.ok("Notifications retrieved", notificationService.inbox(userId(jwt), type, read, page, size));
	}

	@GetMapping("/notifications/unread-count")
	@Operation(summary = "읽지 않은 알림 수 조회")
	public ApiResponse<UnreadNotificationCountResponse> unreadCount(@AuthenticationPrincipal Jwt jwt) {
		return ApiResponse.ok("Unread notification count retrieved", notificationService.unreadCount(userId(jwt)));
	}

	@PutMapping("/notifications/{notificationId}/read")
	@Operation(summary = "알림 읽음 처리")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "읽음 처리 완료", useReturnTypeSchema = true)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "내 알림함에 해당 알림 없음",
			content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiResponse.class)))
	public ApiResponse<NotificationReadResponse> markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable long notificationId) {
		return ApiResponse.ok("Notification marked as read", notificationService.markRead(userId(jwt), notificationId));
	}

	@PutMapping("/notifications/read-all")
	@Operation(summary = "모든 알림 읽음 처리")
	public ApiResponse<NotificationReadAllResponse> markAllRead(@AuthenticationPrincipal Jwt jwt) {
		return ApiResponse.ok("Notifications marked as read", notificationService.markAllRead(userId(jwt)));
	}

	private static long userId(Jwt jwt) {
		return Long.parseLong(jwt.getSubject());
	}
}
