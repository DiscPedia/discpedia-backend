package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1NewReleaseDtos.NewReleaseDetailResponse;
import com.discpedia.dto.v1.V1NewReleaseDtos.NewReleaseResponse;
import com.discpedia.service.v1.V1NewReleaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/new-releases")
@Tag(name = "V1 New Releases", description = "클라이언트 신보 API 명세")
public class V1NewReleaseController {

	private final V1NewReleaseService newReleaseService;

	@GetMapping
	@Operation(summary = "알라딘 저장 신보 목록")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<NewReleaseResponse>> newReleases(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ApiResponse.ok("New releases retrieved", newReleaseService.newReleases(page, size));
	}

	@GetMapping("/{aladinItemId}")
	@Operation(summary = "알라딘 신보 상세")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<NewReleaseDetailResponse> newRelease(@PathVariable long aladinItemId) {
		return ApiResponse.ok("New release detail retrieved", newReleaseService.newRelease(aladinItemId));
	}
}
