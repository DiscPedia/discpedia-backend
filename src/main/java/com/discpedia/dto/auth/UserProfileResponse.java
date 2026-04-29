package com.discpedia.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.security.oauth2.jwt.Jwt;

@Schema(description = "로그인 사용자 프로필")
public record UserProfileResponse(
		@Schema(description = "JWT subject", example = "1")
		String subject,
		@Schema(description = "OAuth 제공자", example = "google")
		String provider,
		@Schema(description = "OAuth 제공자의 사용자 식별자", example = "123456789")
		String providerId,
		@Schema(description = "이메일", example = "user@example.com")
		String email,
		@Schema(description = "사용자 이름", example = "Disc User")
		String name) {

	public static UserProfileResponse from(Jwt jwt) {
		return new UserProfileResponse(
				jwt.getSubject(),
				jwt.getClaimAsString("provider"),
				jwt.getClaimAsString("providerId"),
				jwt.getClaimAsString("email"),
				jwt.getClaimAsString("name"));
	}
}
