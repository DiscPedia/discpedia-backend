package com.discpedia.config;

import com.discpedia.dto.auth.RefreshToken;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class RefreshTokenCookieFactory {

	private final JwtProperties properties;

	public ResponseCookie create(RefreshToken refreshToken) {
		return baseCookie(refreshToken.token())
				.maxAge(Duration.ofSeconds(refreshToken.expiresIn()))
				.build();
	}

	public ResponseCookie clear() {
		return baseCookie("")
				.maxAge(Duration.ZERO)
				.build();
	}

	private ResponseCookie.ResponseCookieBuilder baseCookie(String value) {
		return ResponseCookie.from(properties.getRefreshCookieName(), value)
				.httpOnly(true)
				.secure(properties.isRefreshCookieSecure())
				.path(properties.getRefreshCookiePath())
				.sameSite(properties.getRefreshCookieSameSite());
	}
}
