package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationReadResponse;
import com.discpedia.dto.v1.V1NotificationDtos.NotificationResponse;
import com.discpedia.service.v1.V1NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/notifications")
@Tag(name = "V1 Notifications", description = "클라이언트 알림 API 명세")
public class V1NotificationController {

	private final V1NotificationService notificationService;

	@GetMapping
	@Operation(summary = "알림 목록")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<NotificationResponse>> notifications(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "false") boolean unreadOnly,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ApiResponse.ok("Notifications retrieved", notificationService.notifications(userId(jwt), unreadOnly, page, size));
	}

	@PatchMapping("/{notificationId}/read")
	@Operation(summary = "알림 읽음 처리")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<NotificationReadResponse> markAsRead(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable long notificationId) {
		return ApiResponse.ok("Notification marked as read", notificationService.markAsRead(userId(jwt), notificationId));
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
