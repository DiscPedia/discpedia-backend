package com.discpedia.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.discpedia.config.JwtProperties;
import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.ApiErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

class GlobalExceptionHandlerTests {

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler(
			new RefreshTokenCookieFactory(new JwtProperties()));

	@Test
	void unhandledV1ExceptionReturnsSafeApiResponse() {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/broken");

		ResponseEntity<?> response = handler.unhandledException(new IllegalStateException("database password leaked"), request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
		assertThat(response.getBody()).isInstanceOf(ApiResponse.class);
		ApiResponse<?> body = (ApiResponse<?>) response.getBody();
		assertThat(body.success()).isFalse();
		assertThat(body.message()).isEqualTo("Internal server error");
		assertThat(body.toString()).doesNotContain("database password leaked");
	}

	@Test
	void typeMismatchOnV1RequestReturnsBadRequestApiResponse() {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/aladin/used");
		MethodArgumentTypeMismatchException exception = new MethodArgumentTypeMismatchException(
				"클래식",
				MusicGenre.class,
				"genre",
				null,
				new IllegalArgumentException("No enum constant"));

		ResponseEntity<?> response = handler.badRequest(exception, request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(response.getBody()).isInstanceOf(ApiResponse.class);
		ApiResponse<?> body = (ApiResponse<?>) response.getBody();
		assertThat(body.success()).isFalse();
		assertThat(body.message()).isEqualTo("Bad request");
		assertThat(body.data()).isInstanceOf(ApiErrorResponse.class);
		ApiErrorResponse error = (ApiErrorResponse) body.data();
		assertThat(error.status()).isEqualTo(HttpStatus.BAD_REQUEST.value());
		assertThat(error.errorCode()).isEqualTo("BAD_REQUEST");
		assertThat(error.path()).isEqualTo("/api/v1/aladin/used");
	}
}
