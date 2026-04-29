package com.discpedia.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "서버 관리 refresh token")
public record RefreshToken(
		@Schema(description = "HttpOnly cookie에 저장할 opaque refresh token")
		String token,
		@Schema(description = "만료까지 남은 초", example = "604800")
		long expiresIn) {
}
