package com.discpedia.dto.v1;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Schema(description = "공통 API 응답")
public record ApiResponse<T>(
		@Schema(description = "요청 성공 여부", example = "true")
		boolean success,

		@Schema(description = "응답 메시지", example = "OK")
		String message,

		@Schema(description = "응답 데이터")
		T data,

		@Schema(description = "응답 생성 시각", example = "2026-05-03T12:00:00Z")
		OffsetDateTime timestamp) {

	public static <T> ApiResponse<T> ok(String message, T data) {
		return new ApiResponse<>(true, message, data, OffsetDateTime.now(ZoneOffset.UTC));
	}

	public static <T> ApiResponse<T> error(String message, T data) {
		return new ApiResponse<>(false, message, data, OffsetDateTime.now(ZoneOffset.UTC));
	}
}
