package com.discpedia.dto.v1;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public final class V1ConcertRecordDtos {

	private V1ConcertRecordDtos() {
	}

	@Schema(name = "P2CreateConcertRecordRequest", description = "artistId 또는 artistName 중 하나 필수")
	public record CreateConcertRecordRequest(
			@Schema(example = "4") Long artistId,
			@Schema(minLength = 1, maxLength = 100, example = "한로로") String artistName,
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, minLength = 1, maxLength = 200,
					example = "2026 한로로 단독 공연") String concertName,
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "관람 완료 날짜. 미래 날짜 불가",
					example = "2026-09-12") LocalDate concertDate,
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, minLength = 1, maxLength = 200,
					example = "올림픽홀") String venue,
			@Schema(maxLength = 200, example = "1층 B구역 12열 8번") String seat,
			@Schema(format = "uri", nullable = true) String posterImageUrl) {
	}

	@Schema(name = "P2UpdateConcertRecordRequest", description = "보낸 필드만 변경 예정")
	public record UpdateConcertRecordRequest(
			Long artistId,
			@Schema(minLength = 1, maxLength = 100) String artistName,
			@Schema(minLength = 1, maxLength = 200) String concertName,
			LocalDate concertDate,
			@Schema(minLength = 1, maxLength = 200) String venue,
			@Schema(maxLength = 200, nullable = true) String seat,
			@Schema(format = "uri", nullable = true) String posterImageUrl) {
	}

	@Schema(name = "P2ConcertArtist")
	public record ConcertArtistResponse(
			@Schema(nullable = true, example = "4") Long artistId,
			@Schema(example = "한로로") String name) {
	}

	@Schema(name = "P2ConcertReviewPreview")
	public record ConcertReviewPreviewResponse(int rating, String contentPreview) {
	}

	@Schema(name = "P2ConcertRecord")
	public record ConcertRecordResponse(
			long concertRecordId,
			String concertName,
			ConcertArtistResponse artist,
			LocalDate concertDate,
			String venue,
			@Schema(nullable = true) String seat,
			@Schema(nullable = true) String posterImageUrl,
			@Schema(nullable = true) ConcertReviewPreviewResponse review,
			int setlistTrackCount,
			OffsetDateTime createdAt,
			OffsetDateTime updatedAt) {
	}

	@Schema(name = "P2ConcertRecordDetail", description = "[2학기 구현 범위: 구현 전] 관람 기록 상세")
	public record ConcertRecordDetailResponse(
			long concertRecordId,
			String concertName,
			ConcertArtistResponse artist,
			LocalDate concertDate,
			String venue,
			@Schema(nullable = true) String seat,
			@Schema(nullable = true) String posterImageUrl,
			@Schema(nullable = true) ConcertReviewResponse review,
			List<SetlistTrack> setlist,
			OffsetDateTime createdAt,
			OffsetDateTime updatedAt) {
	}

	@Schema(name = "P2SaveConcertReviewRequest")
	public record SaveConcertReviewRequest(
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1", maximum = "5", example = "5") Integer rating,
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, minLength = 1, maxLength = 5000) String content) {
	}

	@Schema(name = "P2ConcertReview")
	public record ConcertReviewResponse(int rating, String content, OffsetDateTime updatedAt) {
	}

	@Schema(name = "P2SaveSetlistRequest")
	public record SaveSetlistRequest(
			@ArraySchema(maxItems = 100, arraySchema = @Schema(requiredMode = Schema.RequiredMode.REQUIRED,
					description = "빈 배열은 전체 삭제"))
			List<SetlistTrack> tracks) {
	}

	@Schema(name = "P2SetlistTrack")
	public record SetlistTrack(
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1", description = "1부터 시작하는 연속 순번") Integer order,
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, minLength = 1, maxLength = 200, example = "입춘") String title,
			@Schema(maxLength = 100) String artistName,
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "false") Boolean encore,
			@Schema(nullable = true, maxLength = 500) String memo) {
	}
}
