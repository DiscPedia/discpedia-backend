package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1ArtistDtos.ArtistSearchItemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/artists")
@Tag(name = "V1 Artists", description = "클라이언트 아티스트 API 명세")
public class V1ArtistController {

	@GetMapping
	@Operation(summary = "아티스트 검색/목록")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<ArtistSearchItemResponse>> artists(
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "30") int size) {
		return ApiResponse.ok(
				"Artists retrieved",
				new PageResponse<>(
						List.of(
								new ArtistSearchItemResponse(1, "잔나비", "잔나비", "Z", true),
								new ArtistSearchItemResponse(2, "백예린", "백예린", "B", false)),
						page,
						size,
						12,
						1,
						false));
	}
}
