package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.V1PerformanceDtos.PerformanceDetailResponse;
import com.discpedia.dto.v1.V1PerformanceDtos.PerformanceListResponse;
import com.discpedia.service.v1.V1PerformanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/performances", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "V1 Performances", description = "KOPIS 대중음악 공연 검색")
@SecurityRequirement(name = "bearerAuth")
public class V1PerformanceController {

	private final V1PerformanceService performanceService;

	@GetMapping("/{kopisId}")
	@Operation(summary = "선택한 공연 정보 조회", description = "관람 기록 등록 폼에 사용할 공연 정보와 출연진·공연시간 안내를 조회합니다.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
	public ApiResponse<PerformanceDetailResponse> performance(
			@PathVariable @Schema(pattern = "^PF[0-9]+$", example = "PF123456") String kopisId) {
		return ApiResponse.ok("Performance retrieved", performanceService.detail(kopisId));
	}

	@GetMapping
	@Operation(summary = "공연 목록·검색", description = "공연명과 최대 31일 기간으로 조회합니다. 기간 생략 시 한국시간 오늘부터 31일입니다.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
	public ApiResponse<PerformanceListResponse> performances(
			@RequestParam(required = false) @Schema(maxLength = 100) String q,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
			@RequestParam(defaultValue = "0") @Schema(minimum = "0", maximum = "998") int page,
			@RequestParam(defaultValue = "20") @Schema(minimum = "1", maximum = "50") int size) {
		return ApiResponse.ok("Performances retrieved", performanceService.list(q, startDate, endDate, page, size));
	}
}
