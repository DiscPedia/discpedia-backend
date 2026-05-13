package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumDetailResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumResponse;
import com.discpedia.service.v1.V1MarketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/market/albums")
@Tag(name = "V1 Market", description = "클라이언트 중고 거래 API 명세")
public class V1MarketController {

	private final V1MarketService marketService;

	@GetMapping
	@Operation(summary = "중고 거래 음반 목록")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<MarketAlbumResponse>> marketAlbums(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ApiResponse.ok(
				"Market albums retrieved",
				marketService.marketAlbums(page, size));
	}

	@GetMapping("/{aladinItemId}")
	@Operation(summary = "알라딘 중고 음반 상세")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<MarketAlbumDetailResponse> marketAlbum(@PathVariable long aladinItemId) {
		return ApiResponse.ok("Market album detail retrieved", marketService.marketAlbum(aladinItemId));
	}
}
