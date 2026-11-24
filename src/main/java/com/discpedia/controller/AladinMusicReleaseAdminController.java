package com.discpedia.controller;

import com.discpedia.dto.aladin.AladinMusicReleaseImportResult;
import com.discpedia.service.aladin.AladinMusicReleaseImportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "aladin")
@RequestMapping("/admin/aladin/music-new-releases")
@Tag(name = "Aladin Music Release Admin", description = "알라딘 음반 신간 수집 관리자 API")
public class AladinMusicReleaseAdminController {

	private final AladinMusicReleaseImportService importService;

	@PostMapping("/import")
	@Operation(summary = "알라딘 음반 신간 수집", description = "알라딘 API에서 음반 신간 목록을 가져와 DB에 저장합니다.")
	@SecurityRequirement(name = "bearerAuth")
	public AladinMusicReleaseImportResult importNewReleases() {
		return importService.importNewReleases();
	}
}
