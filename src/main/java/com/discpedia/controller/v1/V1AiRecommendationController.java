package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.V1AiDtos.FeedbackRequest;
import com.discpedia.dto.v1.V1AiDtos.WeeklyRecommendationResponse;
import com.discpedia.service.ai.AiRecommendationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ai/recommendations")
@Tag(name = "V1 AI Recommendations", description = "주간 취향 분석, 음반 추천 및 피드백")
@SecurityRequirement(name = "bearerAuth")
public class V1AiRecommendationController {

	private final AiRecommendationService recommendations;

	@GetMapping("/current")
	@Operation(summary = "최근 취향 분석과 주간 추천 조회")
	public ApiResponse<WeeklyRecommendationResponse> current(@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "5") @Min(1) @Max(5) int limit) {
		return ApiResponse.ok("Recommendations retrieved", recommendations.current(userId(jwt), limit));
	}

	@PostMapping("/refresh")
	@Operation(summary = "이번 주 취향 분석과 추천 갱신")
	public ApiResponse<WeeklyRecommendationResponse> refresh(@AuthenticationPrincipal Jwt jwt) {
		return ApiResponse.ok("Recommendations refreshed", recommendations.refresh(userId(jwt)));
	}

	@PutMapping("/feedback/{albumId}")
	@Operation(summary = "관심 없는 추천 음반 숨기기")
	public ApiResponse<Void> feedback(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive long albumId,
			@Valid @RequestBody FeedbackRequest request) {
		recommendations.dismiss(userId(jwt), albumId);
		return ApiResponse.ok("Recommendation dismissed", null);
	}

	private static long userId(Jwt jwt) {
		return Long.parseLong(jwt.getSubject());
	}
}
