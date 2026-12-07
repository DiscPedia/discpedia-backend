package com.discpedia.dto.v1;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class V1ReviewDtos {

	private static final String HIDDEN_DESCRIPTION =
			"서로 다른 사용자 3명 이상의 신고로 모든 사용자의 공개 리뷰 목록에서 숨겨졌는지 여부. 작성자 화면의 '신고된 리뷰' 표시에 사용";

	private V1ReviewDtos() {
	}

	public record ReviewWriterResponse(
			@Schema(example = "user-1") String userId,
			@Schema(example = "음악매니아") String nickname,
			@Schema(example = "음") String profileInitial) {
	}

	public record ReviewResponse(
			@Schema(example = "1") long reviewId,
			ReviewWriterResponse writer,
			@Schema(example = "5.0") double rating,
			@Schema(example = "음질이 너무 좋네요. 역시 명반입니다. 꼭 들어보세요!") String content,
			@Schema(example = "1993") int likeCount,
			@Schema(example = "true") boolean likedByMe,
			@Schema(example = "0") int commentCount,
			@Schema(example = "2026-04-05T12:00:00") LocalDateTime createdAt) {
	}

	public record CreateReviewRequest(
			@DecimalMin("0.0") @DecimalMax("5.0") @Schema(example = "4.5") double rating,
			@NotBlank @Schema(example = "처음 입문하기 좋은 앨범인 것 같아요. 추천합니다.") String content) {
	}

	public record ReviewMutationResponse(
			@Schema(example = "10") long reviewId,
			@Schema(example = "393132321") Long albumId,
			@Schema(example = "4.5") double rating,
			@Schema(example = "처음 입문하기 좋은 앨범인 것 같아요. 추천합니다.") String content,
			@Schema(example = "2026-05-03T12:00:00") LocalDateTime createdAt,
			@Schema(description = HIDDEN_DESCRIPTION, example = "false") boolean hidden) {
	}

	public record ReviewLikeResponse(
			@Schema(example = "1") long reviewId,
			@Schema(example = "12") int likeCount,
			@Schema(example = "true") boolean likedByMe) {
	}

	public record MyReviewResponse(
			@Schema(example = "1") long reviewId,
			V1AlbumDtos.AlbumBriefResponse album,
			@Schema(example = "5.0") double rating,
			@Schema(example = "좋음, 좋음, 좋음!") String content,
			@Schema(example = "2026-04-05T12:00:00") LocalDateTime createdAt,
			@Schema(description = HIDDEN_DESCRIPTION, example = "false") boolean hidden) {
	}

	/**
	 * 리뷰 신고 요청. {@code reason}은 {@link ApiEnums.ReviewReportReason} 값만 허용하며,
	 * 잘못된 값은 enum 역직렬화 오류 대신 {@code VALIDATION_ERROR}로 응답하도록 문자열로 받는다.
	 * {@code detail}은 앞뒤 공백을 제거하고, 비어 있으면 {@code null}로 저장한다.
	 */
	public record ReportReviewRequest(
			@NotNull
			@Pattern(regexp = "SPAM|ABUSE|SEXUAL|PERSONAL_INFO|OTHER")
			@Schema(
					allowableValues = {"SPAM", "ABUSE", "SEXUAL", "PERSONAL_INFO", "OTHER"},
					example = "SPAM")
			String reason,
			@Size(max = 500)
			@Schema(nullable = true, maxLength = 500, example = "광고 링크가 반복해서 올라옵니다.")
			String detail) {

		public ReportReviewRequest {
			detail = detail == null || detail.isBlank() ? null : detail.strip();
		}
	}

	public record ReviewReportResponse(
			@Schema(example = "1") long reportId,
			@Schema(description = "신고 누적으로 모든 사용자의 공개 리뷰 목록에서 숨겨졌는지 여부", example = "false")
			boolean hidden) {
	}
}
