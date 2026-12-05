package com.discpedia.dto.v1;

import com.discpedia.dto.v1.P2ApiEnums.AttendanceStatus;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.hibernate.validator.constraints.CodePointLength;
import tools.jackson.databind.JsonNode;

public final class V1ConcertRecordDtos {

	private V1ConcertRecordDtos() {
	}

	@Schema(name = "P2CreateConcertRecordRequest", description = "artistId 또는 artistName 중 하나 필수")
	public record CreateConcertRecordRequest(
			@Positive @Schema(example = "4") Long artistId,
			@Size(max = 100) @Schema(minLength = 1, maxLength = 100, example = "한로로") String artistName,
			@NotBlank @Size(max = 200)
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, minLength = 1, maxLength = 200,
					example = "2026 한로로 단독 공연") String concertName,
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "공연 날짜. 예정 공연은 미래 날짜 가능",
					example = "2026-09-12") LocalDate concertDate,
			@Pattern(regexp = "(?:[01]\\d|2[0-3]):[0-5]\\d")
			@Schema(nullable = true, example = "19:00", description = "한국시간 HH:mm") String startTime,
			@Size(max = 100) @Schema(nullable = true, maxLength = 100, example = "2회차") String sessionLabel,
			@Schema(description = "생략 시 PLANNED") AttendanceStatus attendanceStatus,
			@NotBlank @Size(max = 200)
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, minLength = 1, maxLength = 200,
					example = "올림픽홀") String venue,
			@Size(max = 200) @Schema(maxLength = 200, example = "1층 B구역 12열 8번") String seat,
			@Size(max = 1000) @Schema(format = "uri", nullable = true) String posterImageUrl) {
	}

	@Schema(name = "P2UpdateConcertRecordRequest", description = "보낸 필드만 변경합니다. 아티스트를 변경할 때는 artistId 또는 artistName 중 하나를 보냅니다.")
	public record UpdateConcertRecordRequest(
			Long artistId,
			@Schema(minLength = 1, maxLength = 100) String artistName,
			@Schema(minLength = 1, maxLength = 200) String concertName,
			LocalDate concertDate,
			@Schema(nullable = true, example = "19:00") String startTime,
			@Schema(nullable = true, maxLength = 100) String sessionLabel,
			AttendanceStatus attendanceStatus,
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
			@Schema(nullable = true, example = "19:00") String startTime,
			@Schema(nullable = true) String sessionLabel,
			AttendanceStatus attendanceStatus,
			String venue,
			@Schema(nullable = true) String seat,
			@Schema(nullable = true) String posterImageUrl,
			@Schema(nullable = true) ConcertReviewPreviewResponse review,
			int setlistTrackCount,
			OffsetDateTime createdAt,
			OffsetDateTime updatedAt) {
	}

	@Schema(name = "P2ConcertRecordDetail", description = "관람 기록 상세")
	public record ConcertRecordDetailResponse(
			long concertRecordId,
			String concertName,
			ConcertArtistResponse artist,
			LocalDate concertDate,
			@Schema(nullable = true, example = "19:00") String startTime,
			@Schema(nullable = true) String sessionLabel,
			AttendanceStatus attendanceStatus,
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
			@NotNull @Min(1) @Max(5)
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1", maximum = "5", example = "5") Integer rating,
			@NotBlank @CodePointLength(max = 5000)
			@Schema(requiredMode = Schema.RequiredMode.REQUIRED, minLength = 1, maxLength = 5000) String content) {

		@JsonCreator
		static SaveConcertReviewRequest fromJson(@JsonProperty("rating") JsonNode rating,
				@JsonProperty("content") JsonNode content) {
			Integer score = rating != null && rating.isIntegralNumber() && rating.canConvertToInt()
					? rating.intValue() : null;
			String body = content != null && content.isString() ? content.asString() : null;
			return new SaveConcertReviewRequest(score, body);
		}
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
