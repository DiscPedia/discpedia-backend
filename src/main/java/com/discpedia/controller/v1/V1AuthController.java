package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.V1AuthDtos.LoginRequest;
import com.discpedia.dto.v1.V1AuthDtos.LoginResponse;
import com.discpedia.dto.v1.V1AuthDtos.OAuthAuthorizeResponse;
import com.discpedia.dto.v1.V1AuthDtos.OAuthLoginRequest;
import com.discpedia.dto.v1.V1AuthDtos.OAuthLoginResponse;
import com.discpedia.dto.v1.V1AuthDtos.SignupRequest;
import com.discpedia.dto.v1.V1AuthDtos.SignupResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "V1 Auth", description = "클라이언트 인증 API 명세")
public class V1AuthController {

	@PostMapping("/signup")
	@Operation(summary = "자체 회원가입")
	public ResponseEntity<ApiResponse<SignupResponse>> signup(@Valid @RequestBody SignupRequest request) {
		SignupResponse data = new SignupResponse(request.userId(), request.nickname(), LocalDateTime.of(2026, 5, 3, 12, 0));
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Signup completed successfully", data));
	}

	@PostMapping("/login")
	@Operation(summary = "자체 로그인")
	public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
		return ApiResponse.ok(
				"Login completed successfully",
				new LoginResponse(request.userId(), "레코드콜렉터", true));
	}

	@PostMapping("/logout")
	@Operation(summary = "로그아웃")
	public ApiResponse<Void> logout() {
		return ApiResponse.ok("Logout completed successfully", null);
	}

	@GetMapping("/oauth/{provider}/authorize")
	@Operation(summary = "OAuth 로그인 URL 발급")
	public ApiResponse<OAuthAuthorizeResponse> authorize(@PathVariable String provider) {
		return ApiResponse.ok(
				"OAuth authorization URL created",
				new OAuthAuthorizeResponse(
						provider,
						"https://kauth.kakao.com/oauth/authorize?client_id=sample&state=opaque-state",
						"opaque-state"));
	}

	@PostMapping("/oauth/{provider}/login")
	@Operation(summary = "OAuth 인가 코드 로그인")
	public ApiResponse<OAuthLoginResponse> oauthLogin(
			@PathVariable String provider,
			@Valid @RequestBody OAuthLoginRequest request) {
		return ApiResponse.ok(
				"OAuth login completed successfully",
				new OAuthLoginResponse(provider + "_123456", "준서초이", provider.toUpperCase(), false));
	}
}
