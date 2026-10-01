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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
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
@RequestMapping(value = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "V1 P2 Notifications", description = P2ApiContract.DESCRIPTION)
@SecurityRequirement(name = "bearerAuth")
@ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(
		responseCode = "501", description = P2ApiContract.DESCRIPTION,
		content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiResponse.class),
				examples = @ExampleObject(value = P2ApiContract.ERROR_EXAMPLE))))
public class V1NotificationController {

	@GetMapping("/me/notification-settings")
	@Operation(summary = P2ApiContract.STATUS + " 내 알림 설정 조회", description = P2ApiContract.DESCRIPTION)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<NotificationSettingsResponse> settings() {
		throw P2ApiContract.notImplemented();
	}

	@PatchMapping("/me/notification-settings")
	@Operation(summary = P2ApiContract.STATUS + " 내 알림 설정 변경", description = P2ApiContract.DESCRIPTION + " 보낸 필드만 변경 예정.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<NotificationSettingsResponse> updateSettings(@RequestBody UpdateNotificationSettingsRequest request) {
		throw P2ApiContract.notImplemented();
	}

	@PostMapping("/me/push-devices")
	@Operation(summary = P2ApiContract.STATUS + " Push 디바이스 등록/토큰 갱신", description = P2ApiContract.DESCRIPTION)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "신규 등록 시 구현 예정 응답", useReturnTypeSchema = true)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "토큰 갱신 시 구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<PushDeviceResponse> registerPushDevice(@RequestBody RegisterPushDeviceRequest request) {
		throw P2ApiContract.notImplemented();
	}

	@DeleteMapping("/me/push-devices/{deviceId}")
	@Operation(summary = P2ApiContract.STATUS + " Push 디바이스 해제", description = P2ApiContract.DESCRIPTION)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답: data=null", useReturnTypeSchema = true)
	public ApiResponse<Void> removePushDevice(@PathVariable Long deviceId) {
		throw P2ApiContract.notImplemented();
	}

	@GetMapping("/notifications")
	@Operation(summary = P2ApiContract.STATUS + " 내 알림 목록 조회", description = P2ApiContract.DESCRIPTION + " 생성 시각 내림차순.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<NotificationPageResponse> notifications(
			@RequestParam(required = false) NotificationType type,
			@RequestParam(defaultValue = "ALL") NotificationReadFilter read,
			@RequestParam(defaultValue = "0") @Schema(minimum = "0") int page,
			@RequestParam(defaultValue = "20") @Schema(minimum = "1", maximum = "100") int size) {
		throw P2ApiContract.notImplemented();
	}

	@GetMapping("/notifications/unread-count")
	@Operation(summary = P2ApiContract.STATUS + " 읽지 않은 알림 수 조회", description = P2ApiContract.DESCRIPTION)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<UnreadNotificationCountResponse> unreadCount() {
		throw P2ApiContract.notImplemented();
	}

	@PutMapping("/notifications/{notificationId}/read")
	@Operation(summary = P2ApiContract.STATUS + " 알림 읽음 처리", description = P2ApiContract.DESCRIPTION)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<NotificationReadResponse> markRead(@PathVariable Long notificationId) {
		throw P2ApiContract.notImplemented();
	}

	@PutMapping("/notifications/read-all")
	@Operation(summary = P2ApiContract.STATUS + " 모든 알림 읽음 처리", description = P2ApiContract.DESCRIPTION)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<NotificationReadAllResponse> markAllRead() {
		throw P2ApiContract.notImplemented();
	}
}
