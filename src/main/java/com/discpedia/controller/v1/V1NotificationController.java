package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationReadResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "V1 Notifications", description = "클라이언트 알림 API 명세")
public class V1NotificationController {

	@GetMapping
	@Operation(summary = "알림 목록")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<NotificationResponse>> notifications(
			@RequestParam(defaultValue = "false") boolean unreadOnly,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ApiResponse.ok(
				"Notifications retrieved",
				new PageResponse<>(
						List.of(new NotificationResponse(
								1,
								"FAVORITE_ARTIST_RELEASE",
								"한로로 신보 발매 예정",
								"자몽살구 클럽 정규 1집 발매 예정",
								"ALBUM",
								101,
								false,
								LocalDateTime.of(2026, 5, 3, 12, 0))),
						page,
						size,
						1,
						1,
						false));
	}

	@PatchMapping("/{notificationId}/read")
	@Operation(summary = "알림 읽음 처리")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<NotificationReadResponse> markAsRead(@PathVariable long notificationId) {
		return ApiResponse.ok(
				"Notification marked as read",
				new NotificationReadResponse(notificationId, true));
	}
}
