package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.V1AiDtos.ChatRequest;
import com.discpedia.dto.v1.V1AiDtos.ChatResponse;
import com.discpedia.service.ai.AiChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ai/chat")
@Tag(name = "V1 AI Recommendations")
@SecurityRequirement(name = "bearerAuth")
public class V1AiChatController {

	private final AiChatService chat;

	@PostMapping
	@Operation(summary = "자연어 조건에 맞는 음반 추천")
	public ApiResponse<ChatResponse> recommend(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChatRequest request) {
		return ApiResponse.ok("AI chat completed", chat.recommend(Long.parseLong(jwt.getSubject()), request));
	}
}
