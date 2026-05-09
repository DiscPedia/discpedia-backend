package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.V1PortfolioDtos.PortfolioReportResponse;
import com.discpedia.service.v1.V1PortfolioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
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
@Tag(name = "V1 Portfolio", description = "클라이언트 포트폴리오 API 명세")
public class V1PortfolioController {

	private final V1PortfolioService portfolioService;

	@GetMapping("/report")
	@Operation(summary = "포트폴리오 리포트")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PortfolioReportResponse> report(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "7") int months) {
		return ApiResponse.ok("Portfolio report retrieved", portfolioService.report(userId(jwt), months));
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
