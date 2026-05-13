package com.discpedia.dto.v1;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public final class V1ReviewDtos {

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
			@Schema(example = "4m2880jivSbbyEGAKfITCa") String albumId,
			@Schema(example = "4.5") double rating,
			@Schema(example = "처음 입문하기 좋은 앨범인 것 같아요. 추천합니다.") String content,
			@Schema(example = "2026-05-03T12:00:00") LocalDateTime createdAt) {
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
			@Schema(example = "2026-04-05T12:00:00") LocalDateTime createdAt) {
	}
}
