package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiEnums.Genre;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/market/albums")
@Tag(name = "V1 Market", description = "클라이언트 중고 거래 API 명세")
public class V1MarketController {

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
				new PageResponse<>(
						List.of(new MarketAlbumResponse(
								301,
								"EP 3집 자몽살구클럽",
								"한로로",
								MediaType.CD,
								"https://cdn.example.com/albums/301.jpg",
								19000,
								6)),
						page,
						size,
						10,
						1,
						false));
	}

	@GetMapping("/{albumId}/summary")
	@Operation(summary = "중고 거래 요약")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<MarketAlbumSummaryResponse> marketSummary(@PathVariable long albumId) {
		return ApiResponse.ok(
				"Market summary retrieved",
				new MarketAlbumSummaryResponse(albumId, 19000, 6, 23000, LocalDateTime.of(2026, 5, 3, 12, 0)));
	}
}
