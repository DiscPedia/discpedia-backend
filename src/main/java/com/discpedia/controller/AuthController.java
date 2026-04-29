package com.discpedia.controller;

import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.dto.auth.AuthTokenResponse;
import com.discpedia.dto.auth.TokenRefreshResult;
import com.discpedia.exception.InvalidRefreshTokenException;
import com.discpedia.service.auth.TokenService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
@RequestMapping("/auth")
public class AuthController {

	private final TokenService tokenService;
	private final RefreshTokenCookieFactory refreshTokenCookieFactory;

	@PostMapping("/refresh")
	public AuthTokenResponse refresh(
			@CookieValue(name = "${app.jwt.refresh-cookie-name:refresh_token}", required = false) String refreshToken,
			HttpServletResponse response) {
		if (refreshToken == null || refreshToken.isBlank()) {
			throw new InvalidRefreshTokenException();
		}
		TokenRefreshResult result = tokenService.rotate(refreshToken);
		response.addHeader(
				HttpHeaders.SET_COOKIE,
				refreshTokenCookieFactory.create(result.tokenPair().refreshToken()).toString());
		return AuthTokenResponse.of(result.tokenPair().accessToken(), result.user());
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(
			@CookieValue(name = "${app.jwt.refresh-cookie-name:refresh_token}", required = false) String refreshToken) {
		if (refreshToken != null && !refreshToken.isBlank()) {
			tokenService.logout(refreshToken);
		}
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, refreshTokenCookieFactory.clear().toString())
				.build();
	}
}
