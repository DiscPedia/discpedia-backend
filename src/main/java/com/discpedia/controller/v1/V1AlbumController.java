package com.discpedia.controller.v1;

import com.discpedia.dto.spotify.SpotifyAlbumSearchResponse;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumDetailResponse;
import com.discpedia.service.spotify.SpotifyAlbumService;
import com.discpedia.service.v1.V1AlbumService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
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
@RequestMapping("/api/v1/albums")
@Tag(name = "V1 Albums", description = "클라이언트 음반 API 명세")
public class V1AlbumController {

	private final SpotifyAlbumService spotifyAlbumService;
	private final V1AlbumService albumService;

	@GetMapping
	@Operation(summary = "Spotify 앨범 검색", description = "Spotify 카탈로그에서 앨범을 검색합니다.")
	@SecurityRequirement(name = "bearerAuth")
	public SpotifyAlbumSearchResponse searchAlbums(
			@RequestParam @NotBlank String q,
			@RequestParam(required = false) @Pattern(regexp = "^[A-Z]{2}$") String market,
			@RequestParam(defaultValue = "5") @Min(1) @Max(10) int limit,
			@RequestParam(defaultValue = "0") @Min(0) @Max(1000) int offset) {
		return spotifyAlbumService.searchAlbums(q, market, limit, offset);
	}

	@GetMapping("/{albumId}")
	@Operation(summary = "음반 상세 조회")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<AlbumDetailResponse> album(@AuthenticationPrincipal Jwt jwt, @PathVariable String albumId) {
		return ApiResponse.ok("Album detail retrieved", albumService.album(userId(jwt), albumId));
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
