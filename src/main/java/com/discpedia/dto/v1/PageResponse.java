package com.discpedia.dto.v1;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "페이지 응답")
public record PageResponse<T>(
		@Schema(description = "현재 페이지 항목")
		List<T> items,

		@Schema(description = "0부터 시작하는 페이지 번호", example = "0")
		int page,

		@Schema(description = "페이지 크기", example = "20")
		int size,

		@Schema(description = "전체 항목 수", example = "120")
		long totalItems,

		@Schema(description = "전체 페이지 수", example = "6")
		int totalPages,

		@Schema(description = "다음 페이지 존재 여부", example = "true")
		boolean hasNext) {
}
