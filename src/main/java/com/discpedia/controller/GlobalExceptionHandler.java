package com.discpedia.controller;

import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.exception.InvalidRefreshTokenException;
import com.discpedia.exception.SpotifyApiException;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RequiredArgsConstructor
@RestControllerAdvice
public class GlobalExceptionHandler {

	private final RefreshTokenCookieFactory refreshTokenCookieFactory;

	@ExceptionHandler(InvalidRefreshTokenException.class)
	ResponseEntity<Void> invalidRefreshToken() {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.header(HttpHeaders.SET_COOKIE, refreshTokenCookieFactory.clear().toString())
				.build();
	}

	@ExceptionHandler({
			ConstraintViolationException.class,
			MissingServletRequestParameterException.class
	})
	ResponseEntity<ApiErrorResponse> badRequest(Exception ex) {
		return ResponseEntity.badRequest().body(new ApiErrorResponse("BAD_REQUEST", ex.getMessage()));
	}

	@ExceptionHandler(SpotifyApiException.class)
	ResponseEntity<ApiErrorResponse> spotifyApiException(SpotifyApiException ex) {
		HttpStatus status = ex.getStatusCode().is4xxClientError()
				? HttpStatus.BAD_GATEWAY
				: HttpStatus.SERVICE_UNAVAILABLE;
		return ResponseEntity.status(status).body(new ApiErrorResponse("SPOTIFY_API_ERROR", ex.getMessage()));
	}

	public record ApiErrorResponse(String code, String message) {
	}
}
