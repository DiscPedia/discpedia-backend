package com.discpedia.dto.v1;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public final class V1UserDtos {

	private V1UserDtos() {
	}

	public record UserProfileResponse(
			@Schema(example = "alice") String userId,
			@Schema(example = "준서초이") String nickname,
			@Schema(example = "내 프로필을 확인하세요") String bio,
			@Schema(nullable = true) String profileImageUrl,
			@Schema(example = "KAKAO") String provider,
			@Schema(example = "true") boolean onboardingCompleted,
			UserStatsResponse stats) {
	}

	public record UserStatsResponse(
			@Schema(example = "25") int collectionCount,
			@Schema(example = "5") int wishlistCount,
			@Schema(example = "12") int reviewCount) {
	}

	public record UpdateProfileRequest(
			@Size(max = 50) @Schema(example = "레코드콜렉터") String nickname,
			@Size(max = 500) @Schema(example = "인디 록 매니아") String bio,
			@Schema(example = "https://cdn.example.com/profile/alice.png") String profileImageUrl) {
	}
}
