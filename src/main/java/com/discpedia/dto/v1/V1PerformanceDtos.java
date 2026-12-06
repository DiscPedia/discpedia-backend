package com.discpedia.dto.v1;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

public final class V1PerformanceDtos {

	private V1PerformanceDtos() {
	}

	@Schema(name = "PerformanceList")
	public record PerformanceListResponse(List<PerformanceResponse> items,
			@Schema(minimum = "0", maximum = "998") int page,
			@Schema(minimum = "1", maximum = "50") int size, boolean hasNext) {
	}

	@Schema(name = "Performance")
	public record PerformanceResponse(
			@Schema(example = "PF123456") String kopisId,
			String concertName,
			@Schema(nullable = true, description = "공연 기간 시작일") LocalDate startDate,
			@Schema(nullable = true, description = "공연 기간 종료일. 실제 관람일은 사용자가 선택") LocalDate endDate,
			@Schema(nullable = true) String venue,
			@Schema(nullable = true, format = "uri") String posterImageUrl) {
	}
}
