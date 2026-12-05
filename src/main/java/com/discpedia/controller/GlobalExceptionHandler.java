package com.discpedia.controller;

import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.exception.InvalidRefreshTokenException;
import com.discpedia.exception.V1ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;
import tools.jackson.core.JacksonException;

@RequiredArgsConstructor
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private final RefreshTokenCookieFactory refreshTokenCookieFactory;

	@ExceptionHandler(InvalidRefreshTokenException.class)
	ResponseEntity<?> invalidRefreshToken(HttpServletRequest request) {
		log.warn("invalid_refresh_token path={}", request.getRequestURI());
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
		if (ex.getStatus().is5xxServerError()) {
			log.error(
					"v1_api_exception path={} status={} errorCode={}",
					request.getRequestURI(),
					ex.getStatus().value(),
					ex.getErrorCode(),
					ex);
		}
		else {
			log.warn(
					"v1_api_exception path={} status={} errorCode={}",
					request.getRequestURI(),
					ex.getStatus().value(),
					ex.getErrorCode());
		}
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
			MethodArgumentTypeMismatchException.class,
			IllegalArgumentException.class
	})
	ResponseEntity<?> badRequest(Exception ex, HttpServletRequest request) {
		log.warn("bad_request path={} type={}", request.getRequestURI(), ex.getClass().getSimpleName());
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

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<?> unreadableMessage(HttpMessageNotReadableException ex, HttpServletRequest request) {
		if ("POST".equals(request.getMethod()) && "/api/v1/concert-records".equals(request.getRequestURI())) {
			for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
				if (cause instanceof JacksonException jackson && jackson.getPath().stream()
						.anyMatch(reference -> "concertDate".equals(reference.getPropertyName()))) {
					return v1Error(HttpStatus.BAD_REQUEST, "INVALID_CONCERT_DATE", "Invalid concert date",
							request.getRequestURI(), Map.of());
				}
			}
		}
		return badRequest(ex, request);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<?> methodArgumentNotValid(MethodArgumentNotValidException ex, HttpServletRequest request) {
		log.warn(
				"validation_failed path={} fieldErrorCount={}",
				request.getRequestURI(),
				ex.getBindingResult().getFieldErrorCount());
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
		log.warn("validation_failed path={} type={}", request.getRequestURI(), ex.getClass().getSimpleName());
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
		log.debug("resource_not_found path={}", request.getRequestURI());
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

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	ResponseEntity<?> methodNotSupported(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
		log.debug("method_not_supported path={} method={}", request.getRequestURI(), ex.getMethod());
		if (isV1Api(request)) {
			return v1Error(
					HttpStatus.METHOD_NOT_ALLOWED,
					"METHOD_NOT_ALLOWED",
					"Method not allowed",
					request.getRequestURI(),
					Map.of());
		}
		return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
				.body(new ApiErrorResponse("METHOD_NOT_ALLOWED", ex.getMessage()));
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<?> unhandledException(Exception ex, HttpServletRequest request) {
		log.error("unhandled_exception path={}", request.getRequestURI(), ex);
		if (isV1Api(request)) {
			return v1Error(
					HttpStatus.INTERNAL_SERVER_ERROR,
					"INTERNAL_SERVER_ERROR",
					"Internal server error",
					request.getRequestURI(),
					Map.of());
		}
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(new ApiErrorResponse("INTERNAL_SERVER_ERROR", "Internal server error"));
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
