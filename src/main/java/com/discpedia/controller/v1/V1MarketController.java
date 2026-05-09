package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiEnums.Genre;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumSummaryResponse;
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
			@RequestParam(required = false) String q,
			@RequestParam(required = false) MediaType mediaType,
			@RequestParam(required = false) Genre genre,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort) {
		return ApiResponse.ok(
				"Market albums retrieved",
				marketService.marketAlbums(q, mediaType, genre, page, size, sort));
	}

	@GetMapping("/{albumId}/summary")
	@Operation(summary = "중고 거래 요약")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<MarketAlbumSummaryResponse> marketSummary(@PathVariable long albumId) {
		return ApiResponse.ok("Market summary retrieved", marketService.summary(albumId));
	}
}
