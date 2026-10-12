package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.V1PortfolioDtos.PortfolioReportResponse;
import com.discpedia.service.v1.V1PortfolioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/portfolio")
@Tag(name = "V1 Portfolio", description = "내 보유 컬렉션의 가치·월별 추이·장르 분포")
@SecurityRequirement(name = "bearerAuth")
public class V1PortfolioController {

	private final V1PortfolioService service;

	@GetMapping("/report")
	@Operation(summary = "내 포트폴리오 조회", description = "months는 현재 월 포함 1~24개월, 기본 6개월. 위시리스트 제외.")
	public ApiResponse<PortfolioReportResponse> report(@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "6") @Schema(minimum = "1", maximum = "24", defaultValue = "6") int months) {
		return ApiResponse.ok("Portfolio report retrieved", service.report(Long.valueOf(jwt.getSubject()), months));
	}
}
