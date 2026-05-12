package com.discpedia.controller;

import com.discpedia.dto.spotify.SpotifyAlbumSearchResponse;
import com.discpedia.service.spotify.SpotifyAlbumService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/albums")
@Tag(name = "Albums", description = "앨범 검색 API")
public class AlbumController {

	private final SpotifyAlbumService albumService;

	@GetMapping
	@Operation(summary = "Spotify 앨범 검색", description = "Spotify 카탈로그에서 앨범을 검색합니다.")
	@SecurityRequirement(name = "bearerAuth")
	public SpotifyAlbumSearchResponse searchAlbums(
			@RequestParam @NotBlank String q,
			@RequestParam(required = false) @Pattern(regexp = "^[A-Z]{2}$") String market,
			@RequestParam(defaultValue = "5") @Min(1) @Max(10) int limit,
			@RequestParam(defaultValue = "0") @Min(0) @Max(1000) int offset) {
		return albumService.searchAlbums(q, market, limit, offset);
	}
}
