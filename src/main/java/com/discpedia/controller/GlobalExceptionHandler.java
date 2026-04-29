package com.discpedia.controller;

import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.exception.InvalidRefreshTokenException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
}
