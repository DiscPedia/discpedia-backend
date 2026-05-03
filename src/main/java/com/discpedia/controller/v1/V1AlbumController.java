package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiEnums.AlbumSection;
import com.discpedia.dto.v1.ApiEnums.AlbumStatus;
import com.discpedia.dto.v1.ApiEnums.Genre;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumArtistResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumDetailResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumSummaryResponse;
import com.discpedia.dto.v1.V1AlbumDtos.CollectionStateResponse;
import com.discpedia.dto.v1.V1AlbumDtos.MarketSummaryResponse;
import com.discpedia.dto.v1.V1AlbumDtos.ReviewSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/albums")
@Tag(name = "V1 Albums", description = "클라이언트 음반 API 명세")
public class V1AlbumController {

	@GetMapping
	@Operation(summary = "음반 검색/목록")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<AlbumSummaryResponse>> albums(
			@RequestParam(required = false) String q,
			@RequestParam(required = false) MediaType mediaType,
			@RequestParam(required = false) Genre genre,
			@RequestParam(required = false) AlbumStatus status,
			@RequestParam(required = false) AlbumSection section,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort) {
		return ApiResponse.ok(
				"Albums retrieved",
				new PageResponse<>(List.of(sampleAlbumSummary()), page, size, 1, 1, false));
	}

	@GetMapping("/{albumId}")
	@Operation(summary = "음반 상세 조회")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<AlbumDetailResponse> album(@PathVariable long albumId) {
		return ApiResponse.ok("Album detail retrieved", sampleAlbumDetail(albumId));
	}

	private static AlbumSummaryResponse sampleAlbumSummary() {
		return new AlbumSummaryResponse(
				201,
				"정규 4집 개화",
				"악뮤",
				LocalDate.of(2026, 4, 7),
				MediaType.CD,
				Genre.K_POP,
				AlbumStatus.PRE_ORDER,
				"https://cdn.example.com/albums/201.jpg",
				24900,
				20800,
				4.5,
				3);
	}

	private static AlbumDetailResponse sampleAlbumDetail(long albumId) {
		return new AlbumDetailResponse(
				albumId,
				"정규 4집 개화",
				new AlbumArtistResponse(10, "악뮤"),
				LocalDate.of(2026, 4, 7),
				MediaType.CD,
				Genre.K_POP,
				"음반>가요>발라드/R&B",
				AlbumStatus.PRE_ORDER,
				"https://cdn.example.com/albums/201.jpg",
				24900,
				20800,
				List.of(
						"1 CD (스탠다드 블랙 / 컬러 바이닐 랜덤 발송)",
						"포스터, 가사지, 포토카드 포함 (초회 한정판 기준)",
						"악뮤 (AKMU) - 정규 4집 개화 - 하드커버 북+CD+가사북"),
				new ReviewSummaryResponse(4.5, 3, Map.of("5", 1, "4", 1, "3", 1, "2", 0, "1", 0)),
				new MarketSummaryResponse(20800, 2),
				new CollectionStateResponse(false, null, false));
	}
}
