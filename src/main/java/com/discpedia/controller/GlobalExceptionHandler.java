package com.discpedia.controller;

import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.exception.InvalidRefreshTokenException;
import com.discpedia.exception.SpotifyApiException;
import com.discpedia.exception.V1ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RequiredArgsConstructor
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private final RefreshTokenCookieFactory refreshTokenCookieFactory;

	@ExceptionHandler(InvalidRefreshTokenException.class)
	ResponseEntity<?> invalidRefreshToken(HttpServletRequest request) {
		ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.header(HttpHeaders.SET_COOKIE, refreshTokenCookieFactory.clear().toString());
		if (isV1Api(request)) {
			com.discpedia.dto.v1.ApiErrorResponse error = new com.discpedia.dto.v1.ApiErrorResponse(
					HttpStatus.UNAUTHORIZED.value(),
					HttpStatus.UNAUTHORIZED.getReasonPhrase(),
					"INVALID_REFRESH_TOKEN",
					request.getRequestURI(),
					Map.of());
			return response.body(ApiResponse.error("Invalid refresh token", error));
		}
		return response.build();
	}

	@ExceptionHandler(V1ApiException.class)
	ResponseEntity<?> v1ApiException(V1ApiException ex, HttpServletRequest request) {
		if (isV1Api(request)) {
			return v1Error(
					ex.getStatus(),
					ex.getErrorCode(),
					ex.getMessage(),
					request.getRequestURI(),
					Map.of());
		}
		return ResponseEntity.status(ex.getStatus()).body(new ApiErrorResponse(ex.getErrorCode(), ex.getMessage()));
	}

	@ExceptionHandler({
			ConstraintViolationException.class,
			MissingServletRequestParameterException.class,
			IllegalArgumentException.class
	})
	ResponseEntity<?> badRequest(Exception ex, HttpServletRequest request) {
		if (isV1Api(request)) {
			return v1Error(
					HttpStatus.BAD_REQUEST,
					"BAD_REQUEST",
					"Bad request",
					request.getRequestURI(),
					Map.of());
		}
		return ResponseEntity.badRequest().body(new ApiErrorResponse("BAD_REQUEST", ex.getMessage()));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<?> methodArgumentNotValid(MethodArgumentNotValidException ex, HttpServletRequest request) {
		if (isV1Api(request)) {
			Map<String, String> fieldErrors = new LinkedHashMap<>();
			for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
				fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
			}
			return v1ValidationError(HttpStatus.BAD_REQUEST, request.getRequestURI(), fieldErrors);
		}
		return ResponseEntity.badRequest().body(new ApiErrorResponse("BAD_REQUEST", ex.getMessage()));
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	ResponseEntity<?> handlerMethodValidation(HandlerMethodValidationException ex, HttpServletRequest request) {
		if (isV1Api(request)) {
			return v1Error(
					HttpStatus.BAD_REQUEST,
					"VALIDATION_ERROR",
					"Validation failed",
					request.getRequestURI(),
					Map.of());
		}
		return ResponseEntity.badRequest().body(new ApiErrorResponse("BAD_REQUEST", ex.getMessage()));
	}

	@ExceptionHandler(NoResourceFoundException.class)
	ResponseEntity<?> noResourceFound(NoResourceFoundException ex, HttpServletRequest request) {
		if (isV1Api(request)) {
			return v1Error(
					HttpStatus.NOT_FOUND,
					"RESOURCE_NOT_FOUND",
					"Resource not found",
					request.getRequestURI(),
					Map.of());
		}
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
				.body(new ApiErrorResponse("RESOURCE_NOT_FOUND", ex.getMessage()));
	}

	@ExceptionHandler(SpotifyApiException.class)
	ResponseEntity<?> spotifyApiException(SpotifyApiException ex, HttpServletRequest request) {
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
		if (isV1Api(request)) {
			return v1Error(
					status,
					"SPOTIFY_API_ERROR",
					ex.getMessage(),
					request.getRequestURI(),
					Map.of());
		}
		return ResponseEntity.status(status).body(new ApiErrorResponse("SPOTIFY_API_ERROR", ex.getMessage()));
	}

	private static boolean isV1Api(HttpServletRequest request) {
		return request.getRequestURI().startsWith("/api/v1/");
	}

	private static ResponseEntity<ApiResponse<com.discpedia.dto.v1.ApiErrorResponse>> v1ValidationError(
			HttpStatus status,
			String path,
			Map<String, String> fieldErrors) {
		com.discpedia.dto.v1.ApiErrorResponse error = com.discpedia.dto.v1.ApiErrorResponse.validation(
				status.value(),
				status.getReasonPhrase(),
				path,
				fieldErrors);
		return ResponseEntity.status(status).body(ApiResponse.error("Validation failed", error));
	}

	private static ResponseEntity<ApiResponse<com.discpedia.dto.v1.ApiErrorResponse>> v1Error(
			HttpStatus status,
			String errorCode,
			String message,
			String path,
			Map<String, String> fieldErrors) {
		com.discpedia.dto.v1.ApiErrorResponse error = new com.discpedia.dto.v1.ApiErrorResponse(
				status.value(),
				status.getReasonPhrase(),
				errorCode,
				path,
				fieldErrors);
		return ResponseEntity.status(status).body(ApiResponse.error(message, error));
	}

	public record ApiErrorResponse(String code, String message) {
	}
}
