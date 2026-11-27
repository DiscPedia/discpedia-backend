package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1AiDtos.ConversationMessageRequest;
import com.discpedia.dto.v1.V1AiDtos.ConversationMessageResponse;
import com.discpedia.dto.v1.V1AiDtos.ConversationResponse;
import com.discpedia.service.ai.AiConversationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ai/conversations")
@Tag(name = "V1 AI Conversations", description = "AI 추천 대화방과 메시지")
@SecurityRequirement(name = "bearerAuth")
public class V1AiConversationController {

	private final AiConversationService conversations;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "새 AI 대화방 생성")
	public ApiResponse<ConversationResponse> create(@AuthenticationPrincipal Jwt jwt) {
		return ApiResponse.ok("Conversation created", conversations.create(userId(jwt)));
	}

	@GetMapping
	@Operation(summary = "내 AI 대화방 조회")
	public ApiResponse<PageResponse<ConversationResponse>> list(@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
		return ApiResponse.ok("Conversations retrieved", conversations.list(userId(jwt), page, size));
	}

	@GetMapping("/{id}/messages")
	@Operation(summary = "AI 대화방 메시지 조회")
	public ApiResponse<PageResponse<ConversationMessageResponse>> history(@AuthenticationPrincipal Jwt jwt,
			@PathVariable UUID id, @RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
		return ApiResponse.ok("Conversation messages retrieved", conversations.history(userId(jwt), id, page, size));
	}

	@PostMapping("/{id}/messages")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "AI 대화방에 메시지 보내기")
	public ApiResponse<ConversationMessageResponse> send(@AuthenticationPrincipal Jwt jwt,
			@PathVariable UUID id, @Valid @RequestBody ConversationMessageRequest request) {
		return ApiResponse.ok("Conversation turn saved", conversations.send(userId(jwt), id, request));
	}

	private static long userId(Jwt jwt) {
		return Long.parseLong(jwt.getSubject());
	}
}
