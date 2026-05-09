package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiEnums.AlbumSection;
import com.discpedia.dto.v1.ApiEnums.AlbumStatus;
import com.discpedia.dto.v1.ApiEnums.Genre;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumDetailResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumSummaryResponse;
import com.discpedia.service.v1.V1AlbumService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/albums")
@Tag(name = "V1 Albums", description = "클라이언트 음반 API 명세")
public class V1AlbumController {

	private final V1AlbumService albumService;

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
				albumService.albums(q, mediaType, genre, status, section, page, size, sort));
	}

	@GetMapping("/{albumId}")
	@Operation(summary = "음반 상세 조회")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<AlbumDetailResponse> album(@AuthenticationPrincipal Jwt jwt, @PathVariable long albumId) {
		return ApiResponse.ok("Album detail retrieved", albumService.album(userId(jwt), albumId));
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
