package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1ArtistDtos.ArtistSearchItemResponse;
import com.discpedia.service.v1.V1ArtistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/artists")
@Tag(name = "V1 Artists", description = "클라이언트 아티스트 API 명세")
public class V1ArtistController {

	private final V1ArtistService artistService;

	@GetMapping
	@Operation(summary = "아티스트 검색/목록")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<ArtistSearchItemResponse>> artists(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "30") int size) {
		return ApiResponse.ok("Artists retrieved", artistService.search(userId(jwt), q, page, size));
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
