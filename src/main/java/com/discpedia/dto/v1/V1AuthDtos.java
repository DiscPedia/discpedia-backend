package com.discpedia.dto.v1;

import com.discpedia.dto.auth.AccessToken;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public final class V1AuthDtos {

	private V1AuthDtos() {
	}

	public record OAuthAuthorizeResponse(
			@Schema(example = "kakao") String provider,
			@Schema(example = "https://kauth.kakao.com/oauth/authorize?...") String authorizationUrl,
			@Schema(example = "opaque-state") String state) {
	}

	public record OAuthLoginRequest(
			@NotBlank @Schema(example = "authorization-code") String code,
			@NotBlank @Schema(example = "opaque-state") String state) {
	}

	public record OAuthLoginResponse(
			AccessToken accessToken,
			@Schema(example = "kakao_123456") String userId,
			@Schema(example = "준서초이") String nickname,
			@Schema(example = "KAKAO") String provider,
			@Schema(example = "false") boolean onboardingCompleted) {
	}
}
