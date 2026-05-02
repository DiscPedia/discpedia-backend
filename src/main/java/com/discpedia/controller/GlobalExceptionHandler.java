package com.discpedia.controller;

import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.exception.InvalidRefreshTokenException;
import com.discpedia.exception.SpotifyApiException;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RequiredArgsConstructor
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private final RefreshTokenCookieFactory refreshTokenCookieFactory;

	@ExceptionHandler(InvalidRefreshTokenException.class)
	ResponseEntity<Void> invalidRefreshToken() {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.header(HttpHeaders.SET_COOKIE, refreshTokenCookieFactory.clear().toString())
				.build();
	}

	@ExceptionHandler({
			ConstraintViolationException.class,
			MissingServletRequestParameterException.class,
			IllegalArgumentException.class
	})
	ResponseEntity<ApiErrorResponse> badRequest(Exception ex) {
		return ResponseEntity.badRequest().body(new ApiErrorResponse("BAD_REQUEST", ex.getMessage()));
	}

	@ExceptionHandler(SpotifyApiException.class)
	ResponseEntity<ApiErrorResponse> spotifyApiException(SpotifyApiException ex) {
		HttpStatus status = ex.getStatusCode().is4xxClientError()
				? HttpStatus.BAD_GATEWAY
				: HttpStatus.SERVICE_UNAVAILABLE;
		if (ex.getCause() == null) {
			log.warn(
					"spotify_api_exception_mapped upstreamStatus={} responseStatus={} message={}",
					ex.getStatusCode().value(),
					status.value(),
					ex.getMessage(),
					ex);
		} else {
			log.warn(
					"spotify_api_exception_mapped upstreamStatus={} responseStatus={} message={}",
					ex.getStatusCode().value(),
					status.value(),
					ex.getMessage());
		}
		return ResponseEntity.status(status).body(new ApiErrorResponse("SPOTIFY_API_ERROR", ex.getMessage()));
	}

	public record ApiErrorResponse(String code, String message) {
	}
}
