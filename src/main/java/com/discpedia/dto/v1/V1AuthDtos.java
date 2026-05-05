package com.discpedia.dto.v1;

import com.discpedia.dto.auth.AccessToken;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class V1AuthDtos {

	private V1AuthDtos() {
	}

	public record SignupRequest(
			@NotBlank @Schema(example = "alice") String userId,
			@NotBlank @Size(min = 8) @Schema(example = "password1234") String password,
			@NotBlank @Schema(example = "레코드콜렉터") String nickname) {
	}

	public record SignupResponse(
			@Schema(example = "alice") String userId,
			@Schema(example = "레코드콜렉터") String nickname,
			@Schema(example = "2026-05-03T12:00:00") LocalDateTime createdAt) {
	}

	public record LoginRequest(
			@NotBlank @Schema(example = "alice") String userId,
			@NotBlank @Schema(example = "password1234") String password) {
	}

	public record LoginResponse(
			@Schema(example = "alice") String userId,
			@Schema(example = "레코드콜렉터") String nickname,
			@Schema(example = "true") boolean onboardingCompleted) {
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
