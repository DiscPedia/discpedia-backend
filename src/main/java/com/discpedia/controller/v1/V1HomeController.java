package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.V1HomeDtos.HomeFeedResponse;
import com.discpedia.service.v1.V1HomeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/home")
@Tag(name = "V1 Home", description = "클라이언트 홈 API 명세")
public class V1HomeController {

	private final V1HomeService homeService;

	@GetMapping
	@Operation(summary = "홈 피드 통합 조회")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<HomeFeedResponse> home(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "10") int newReleaseLimit,
			@RequestParam(defaultValue = "10") int marketLimit,
			@RequestParam(defaultValue = "10") int commentLimit,
			@RequestParam(defaultValue = "10") int artistNewsLimit) {
		return ApiResponse.ok("Home feed retrieved", homeService.home(
				userId(jwt),
				newReleaseLimit,
				marketLimit,
				commentLimit,
				artistNewsLimit));
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
