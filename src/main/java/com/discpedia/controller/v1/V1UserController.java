package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1ArtistDtos.FavoriteArtistResponse;
import com.discpedia.dto.v1.V1ArtistDtos.UpdateFavoriteArtistsRequest;
import com.discpedia.dto.v1.V1ArtistDtos.UpdateFavoriteArtistsResponse;
import com.discpedia.dto.v1.V1ReviewDtos.MyReviewResponse;
import com.discpedia.dto.v1.V1UserDtos.UpdateProfileRequest;
import com.discpedia.dto.v1.V1UserDtos.UserProfileResponse;
import com.discpedia.service.auth.V1UserService;
import com.discpedia.service.v1.V1ArtistService;
import com.discpedia.service.v1.V1ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
	private final V1ArtistService artistService;
	private final V1ReviewService reviewService;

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
	public ApiResponse<List<FavoriteArtistResponse>> favoriteArtists(@AuthenticationPrincipal Jwt jwt) {
		return ApiResponse.ok("Favorite artists retrieved", artistService.favoriteArtists(userId(jwt)));
	}

	@PutMapping("/favorite-artists")
	@Operation(summary = "관심 아티스트 저장")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<UpdateFavoriteArtistsResponse> updateFavoriteArtists(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody UpdateFavoriteArtistsRequest request) {
		return ApiResponse.ok("Favorite artists updated", artistService.updateFavoriteArtists(userId(jwt), request));
	}

	@GetMapping("/reviews")
	@Operation(summary = "내 리뷰 모아보기")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<MyReviewResponse>> myReviews(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ApiResponse.ok("My reviews retrieved", reviewService.myReviews(userId(jwt), page, size));
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
