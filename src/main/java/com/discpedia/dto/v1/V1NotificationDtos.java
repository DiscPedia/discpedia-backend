package com.discpedia.dto.v1;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public final class V1NotificationDtos {

	private V1NotificationDtos() {
	}

	public record NotificationResponse(
			@Schema(example = "1") long notificationId,
			@Schema(example = "FAVORITE_ARTIST_RELEASE") String type,
			@Schema(example = "한로로 신보 발매 예정") String title,
			@Schema(example = "자몽살구 클럽 정규 1집 발매 예정") String body,
			@Schema(example = "ALBUM") String targetType,
			@Schema(example = "101") long targetId,
			@Schema(example = "false") boolean read,
			@Schema(example = "2026-05-03T12:00:00") LocalDateTime createdAt) {
	}

	public record NotificationReadResponse(
			@Schema(example = "1") long notificationId,
			@Schema(example = "true") boolean read) {
	}
}
