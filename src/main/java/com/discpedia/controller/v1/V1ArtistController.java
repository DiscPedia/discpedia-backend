package com.discpedia.controller.v1;

import com.discpedia.dto.spotify.SpotifyArtistSearchResponse;
import com.discpedia.service.spotify.SpotifyArtistService;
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
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/artists")
@Tag(name = "V1 Artists", description = "클라이언트 아티스트 API 명세")
public class V1ArtistController {

	private final SpotifyArtistService spotifyArtistService;

	@GetMapping
	@Operation(summary = "Spotify 아티스트 검색", description = "Spotify 카탈로그에서 아티스트를 검색합니다.")
	@SecurityRequirement(name = "bearerAuth")
	public SpotifyArtistSearchResponse artists(
			@RequestParam @NotBlank String q,
			@RequestParam(required = false) @Pattern(regexp = "^[A-Z]{2}$") String market,
			@RequestParam(defaultValue = "20") @Min(1) @Max(50) int limit,
			@RequestParam(defaultValue = "0") @Min(0) @Max(1000) int offset) {
		return spotifyArtistService.searchArtists(q, market, limit, offset);
	}
}
