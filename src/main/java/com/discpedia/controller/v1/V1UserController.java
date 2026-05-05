package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumBriefResponse;
import com.discpedia.dto.v1.V1ArtistDtos.FavoriteArtistResponse;
import com.discpedia.dto.v1.V1ArtistDtos.UpdateFavoriteArtistsRequest;
import com.discpedia.dto.v1.V1ArtistDtos.UpdateFavoriteArtistsResponse;
import com.discpedia.dto.v1.V1ReviewDtos.MyReviewResponse;
import com.discpedia.dto.v1.V1UserDtos.UpdateProfileRequest;
import com.discpedia.dto.v1.V1UserDtos.UserProfileResponse;
import com.discpedia.service.auth.V1UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/me")
@Tag(name = "V1 User", description = "클라이언트 사용자 API 명세")
public class V1UserController {

	private final V1UserService userService;

	@GetMapping
	@Operation(summary = "내 프로필 조회")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<UserProfileResponse> me(@AuthenticationPrincipal Jwt jwt) {
		return ApiResponse.ok("My profile retrieved", userService.getProfile(userId(jwt)));
	}

	@PatchMapping
	@Operation(summary = "내 프로필 수정")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<UserProfileResponse> updateMe(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody UpdateProfileRequest request) {
		return ApiResponse.ok("My profile retrieved", userService.updateProfile(userId(jwt), request));
	}

	@GetMapping("/favorite-artists")
	@Operation(summary = "관심 아티스트 조회")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<List<FavoriteArtistResponse>> favoriteArtists() {
		return ApiResponse.ok("Favorite artists retrieved", sampleFavoriteArtists());
	}

	@PutMapping("/favorite-artists")
	@Operation(summary = "관심 아티스트 저장")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<UpdateFavoriteArtistsResponse> updateFavoriteArtists(
			@Valid @RequestBody UpdateFavoriteArtistsRequest request) {
		return ApiResponse.ok(
				"Favorite artists updated",
				new UpdateFavoriteArtistsResponse(sampleFavoriteArtists(), request.completeOnboarding()));
	}

	@GetMapping("/reviews")
	@Operation(summary = "내 리뷰 모아보기")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<MyReviewResponse>> myReviews(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ApiResponse.ok(
				"My reviews retrieved",
				new PageResponse<>(
						List.of(new MyReviewResponse(
								1,
								new AlbumBriefResponse(
										201,
										"정규 4집 개화",
										"악뮤",
										"https://cdn.example.com/albums/201.jpg"),
								5.0,
								"좋음, 좋음, 좋음!",
								LocalDateTime.of(2026, 4, 5, 12, 0))),
						page,
						size,
						12,
						1,
						false));
	}

	private static List<FavoriteArtistResponse> sampleFavoriteArtists() {
		return List.of(
				new FavoriteArtistResponse(1, "잔나비", "Z"),
				new FavoriteArtistResponse(4, "한로로", "H"));
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
