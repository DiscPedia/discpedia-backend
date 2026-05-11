package com.discpedia.controller.v1;

import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.dto.auth.OAuthLoginResult;
import com.discpedia.dto.auth.TokenPair;
import com.discpedia.dto.auth.TokenRefreshResult;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.V1AuthDtos.OAuthAuthorizeResponse;
import com.discpedia.dto.v1.V1AuthDtos.OAuthLoginRequest;
import com.discpedia.dto.v1.V1AuthDtos.OAuthLoginResponse;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.InvalidRefreshTokenException;
import com.discpedia.service.auth.TokenService;
import com.discpedia.service.auth.V1OAuthAuthorizationService;
import com.discpedia.service.auth.V1OAuthLoginApiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "V1 Auth", description = "클라이언트 인증 API 명세")
public class V1AuthController {

	private final V1OAuthAuthorizationService authorizationService;
	private final V1OAuthLoginApiService oauthLoginApiService;
	private final TokenService tokenService;
	private final RefreshTokenCookieFactory refreshTokenCookieFactory;

	@PostMapping("/refresh")
	@Operation(summary = "토큰 재발급")
	public ResponseEntity<ApiResponse<OAuthLoginResponse>> refresh(
			@CookieValue(name = "${app.jwt.refresh-cookie-name:refresh_token}", required = false) String refreshToken,
			HttpServletResponse response) {
		if (refreshToken == null || refreshToken.isBlank()) {
			throw new InvalidRefreshTokenException();
		}
		TokenRefreshResult result = tokenService.rotate(refreshToken);
		response.addHeader(
				HttpHeaders.SET_COOKIE,
				refreshTokenCookieFactory.create(result.tokenPair().refreshToken()).toString());
		return ResponseEntity.ok(ApiResponse.ok(
				"Token refreshed successfully",
				toOAuthLoginResponse(result.tokenPair(), result.user())));
	}

	@PostMapping("/logout")
	@Operation(summary = "로그아웃")
	public ResponseEntity<ApiResponse<Void>> logout(
			@CookieValue(name = "${app.jwt.refresh-cookie-name:refresh_token}", required = false) String refreshToken) {
		if (refreshToken != null && !refreshToken.isBlank()) {
			tokenService.logout(refreshToken);
		}
		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, refreshTokenCookieFactory.clear().toString())
				.body(ApiResponse.ok("Logout completed successfully", null));
	}

	@GetMapping("/oauth/{provider}/authorize")
	@Operation(summary = "OAuth 로그인 URL 발급")
	public ApiResponse<OAuthAuthorizeResponse> authorize(@PathVariable String provider, HttpServletRequest request) {
		var result = authorizationService.authorize(provider, request);
		return ApiResponse.ok(
				"OAuth authorization URL created",
				new OAuthAuthorizeResponse(
						result.provider(),
						result.authorizationUrl(),
						result.state()));
	}

	@PostMapping("/oauth/{provider}/login")
	@Operation(summary = "OAuth 인가 코드 로그인")
	public ResponseEntity<ApiResponse<OAuthLoginResponse>> oauthLogin(
			@PathVariable String provider,
			@Valid @RequestBody OAuthLoginRequest request,
			HttpServletRequest servletRequest,
			HttpServletResponse response) {
		OAuthLoginResult result = oauthLoginApiService.login(
				provider,
				request.code(),
				request.state(),
				servletRequest);
		response.addHeader(
				HttpHeaders.SET_COOKIE,
				refreshTokenCookieFactory.create(result.tokenPair().refreshToken()).toString());
		return ResponseEntity.ok(ApiResponse.ok(
				"OAuth login completed successfully",
				toOAuthLoginResponse(result)));
	}

	private static OAuthLoginResponse toOAuthLoginResponse(OAuthLoginResult result) {
		return toOAuthLoginResponse(result.tokenPair(), result.user());
	}

	private static OAuthLoginResponse toOAuthLoginResponse(TokenPair tokenPair, UserEntity user) {
		return new OAuthLoginResponse(
				tokenPair.accessToken(),
				user.getId() == null ? null : user.getId().toString(),
				user.getNickname(),
				user.getProvider().toUpperCase(),
				user.isOnboardingCompleted());
	}
}
