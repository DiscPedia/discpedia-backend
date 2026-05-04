package com.discpedia.dto.v1;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;

@Schema(description = "공통 API 오류 응답 데이터")
public record ApiErrorResponse(
		@Schema(description = "HTTP 상태 코드", example = "400")
		int status,

		@Schema(description = "HTTP 오류 이름", example = "Bad Request")
		String error,

		@Schema(description = "클라이언트 오류 코드", example = "VALIDATION_ERROR")
		String errorCode,

		@Schema(description = "요청 경로", example = "/api/v1/collections")
		String path,

		@Schema(description = "필드별 validation 오류")
		Map<String, String> fieldErrors) {

	public static ApiErrorResponse of(int status, String error, String errorCode, String path) {
		return new ApiErrorResponse(status, error, errorCode, path, Map.of());
	}

	public static ApiErrorResponse validation(int status, String error, String path, Map<String, String> fieldErrors) {
		return new ApiErrorResponse(status, error, "VALIDATION_ERROR", path, fieldErrors);
	}
}
