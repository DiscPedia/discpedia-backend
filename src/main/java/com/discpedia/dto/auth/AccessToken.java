package com.discpedia.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "JWT 액세스 토큰")
public record AccessToken(
		@Schema(description = "Bearer 인증에 사용할 JWT", example = "eyJhbGciOiJIUzI1NiJ9...")
		String token,
		@Schema(description = "토큰 타입", example = "Bearer")
		String tokenType,
		@Schema(description = "만료까지 남은 초", example = "3600")
		long expiresIn) {
}
