package com.discpedia.controller.v1;

import com.discpedia.dto.v1.V1ArtistDtos.ArtistSearchResponse;
import com.discpedia.service.v1.V1ArtistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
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

	private final V1ArtistService artistService;

	@GetMapping
	@Operation(summary = "아티스트 검색", description = "DiscPedia 내부 아티스트 목록에서 검색합니다.")
	@SecurityRequirement(name = "bearerAuth")
	public ArtistSearchResponse artists(
			@RequestParam @NotBlank String q,
			@RequestParam(defaultValue = "20") @Min(1) @Max(50) int limit,
			@RequestParam(defaultValue = "0") @Min(0) @Max(1000) int offset) {
		return artistService.searchArtists(q, limit, offset);
	}
}
