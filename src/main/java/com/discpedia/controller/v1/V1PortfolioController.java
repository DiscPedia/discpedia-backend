package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.V1PortfolioDtos.CategoryDistributionResponse;
import com.discpedia.dto.v1.V1PortfolioDtos.PortfolioReportResponse;
import com.discpedia.dto.v1.V1PortfolioDtos.ValueHistoryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/portfolio")
@Tag(name = "V1 Portfolio", description = "클라이언트 포트폴리오 API 명세")
public class V1PortfolioController {

	@GetMapping("/report")
	@Operation(summary = "[구현 전] 포트폴리오 리포트")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PortfolioReportResponse> report(@RequestParam(defaultValue = "7") int months) {
		return ApiResponse.ok("Portfolio report retrieved", sampleReport());
	}

	private static PortfolioReportResponse sampleReport() {
		return new PortfolioReportResponse(
				1274000,
				24000,
				15.2,
				25,
				List.of(
						new ValueHistoryResponse("2025-10", "10월", 320000),
						new ValueHistoryResponse("2026-04", "4월", 1274000)),
				List.of(
						new CategoryDistributionResponse("음반>가요>LP", "LP", 8, 32.0),
						new CategoryDistributionResponse("음반>해외음악>CD", "CD", 5, 20.0)));
	}
}
