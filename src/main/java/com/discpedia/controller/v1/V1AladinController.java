package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumDetailResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumSearchResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumResponse;
import com.discpedia.dto.v1.V1NewReleaseDtos.NewReleaseResponse;
import com.discpedia.service.v1.V1AlbumService;
import com.discpedia.service.v1.V1MarketService;
import com.discpedia.service.v1.NewReleaseFeed;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping({"/api/v1/catalog", "/api/v1/aladin"})
@Tag(name = "V1 Catalog", description = "음반 검색, 상세, 신보, 중고 매물")
public class V1AladinController {

	private final V1AlbumService albumService;
	private final NewReleaseFeed newReleaseService;
	private final V1MarketService marketService;

	@GetMapping
	@Operation(summary = "음반 검색", description = "음반 상품을 앨범명과 가수명으로 검색합니다.")
	@SecurityRequirement(name = "bearerAuth")
	public AlbumSearchResponse searchAlbums(
			@RequestParam @NotBlank String q,
			@RequestParam(required = false) String artist,
			@RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit,
			@RequestParam(defaultValue = "0") @Min(0) @Max(199) int offset) {
		return albumService.searchAlbums(q, artist, limit, offset);
	}

	@GetMapping("/{aladinItemId}")
	@Operation(summary = "음반 상세 조회")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<AlbumDetailResponse> album(@AuthenticationPrincipal Jwt jwt, @PathVariable Long aladinItemId) {
		return ApiResponse.ok("Album detail retrieved", albumService.album(userId(jwt), aladinItemId));
	}

	@GetMapping("/new-releases")
	@Operation(summary = "신보 목록")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<NewReleaseResponse>> newReleases(
			@RequestParam(required = false) MediaType mediaType,
			@RequestParam(required = false) MusicGenre genre,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ApiResponse.ok("New releases retrieved", newReleaseService.newReleases(mediaType, genre, page, size));
	}

	@GetMapping("/used")
	@Operation(summary = "중고 음반 목록", description = "예스24 모드는 판매 중인 중고 베스트셀러를 제공합니다.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "503", description = "공급처에 연결할 수 없습니다.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<MarketAlbumResponse>> usedAlbums(
			@RequestParam(required = false) MediaType mediaType,
			@RequestParam(required = false) MusicGenre genre,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ApiResponse.ok("Market albums retrieved", marketService.marketAlbums(mediaType, genre, page, size));
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
