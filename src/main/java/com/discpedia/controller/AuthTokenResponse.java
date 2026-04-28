package com.discpedia.controller;

import com.discpedia.entity.UserEntity;
import com.discpedia.service.AccessToken;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "OAuth 로그인 성공 후 발급되는 JWT 응답")
public record AuthTokenResponse(
		@Schema(description = "액세스 토큰")
		AccessToken accessToken,
		@Schema(description = "로그인 사용자")
		OAuthUserResponse user) {

	public static AuthTokenResponse of(AccessToken accessToken, UserEntity user) {
		return new AuthTokenResponse(accessToken, OAuthUserResponse.from(user));
	}

	public record OAuthUserResponse(
			@Schema(description = "사용자 ID", example = "1")
			Long id,
			@Schema(description = "OAuth 제공자", example = "google")
			String provider,
			@Schema(description = "OAuth 제공자의 사용자 식별자", example = "123456789")
			String providerId,
			@Schema(description = "이메일", example = "user@example.com")
			String email,
			@Schema(description = "사용자 이름", example = "Disc User")
			String name,
			@Schema(description = "프로필 이미지 URL", example = "https://example.com/profile.png")
			String pictureUrl) {

		static OAuthUserResponse from(UserEntity user) {
			return new OAuthUserResponse(
					user.getId(),
					user.getProvider(),
					user.getProviderId(),
					user.getEmail(),
					user.getName(),
					user.getPictureUrl());
		}
	}
}
