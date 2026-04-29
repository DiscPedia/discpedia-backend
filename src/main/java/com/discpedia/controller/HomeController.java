package com.discpedia.controller;

import com.discpedia.dto.auth.UserProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Home", description = "API 상태와 내 프로필 API")
public class HomeController {

	@GetMapping("/")
	@Operation(summary = "API 상태", description = "서버 상태와 OAuth 로그인 시작 경로를 반환합니다.")
	public Map<String, String> home() {
		return Map.of(
				"name", "discpedia",
				"status", "ok",
				"googleLoginUrl", "/oauth2/authorization/google",
				"kakaoLoginUrl", "/oauth2/authorization/kakao");
	}

	@GetMapping("/me")
	@Operation(summary = "내 프로필 조회", description = "Bearer JWT에 담긴 사용자 프로필 정보를 반환합니다.")
	@SecurityRequirement(name = "bearerAuth")
	public UserProfileResponse me(@AuthenticationPrincipal Jwt jwt) {
		return UserProfileResponse.from(jwt);
	}
}
