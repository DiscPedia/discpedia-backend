package com.discpedia.dto.aladin;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "알라딘 음반 신간 수집 결과")
public record AladinMusicReleaseImportResult(
		@Schema(description = "알라딘 API에서 새로 수집 대상으로 판단한 항목 수", example = "20")
		int fetchedCount,
		@Schema(description = "DB에 저장한 항목 수", example = "20")
		int savedCount,
		@Schema(description = "이미 저장된 최신 항목을 만나 수집을 중단했는지 여부", example = "true")
		boolean stoppedByExistingItem) {
}
