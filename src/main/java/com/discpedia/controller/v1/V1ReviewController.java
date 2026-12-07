package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiEnums.ReviewSort;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1ReviewDtos.CreateReviewRequest;
import com.discpedia.dto.v1.V1ReviewDtos.ReportReviewRequest;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewLikeResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewMutationResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewReportResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewResponse;
import com.discpedia.service.v1.V1ReviewReportService;
import com.discpedia.service.v1.V1ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Tag(name = "V1 Reviews", description = "클라이언트 리뷰 API 명세")
public class V1ReviewController {

	private final V1ReviewService reviewService;
	private final V1ReviewReportService reviewReportService;

	@GetMapping("/albums/{aladinItemId}/reviews")
	@Operation(summary = "음반 리뷰 목록")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<ReviewResponse>> reviews(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Long aladinItemId,
			@RequestParam(defaultValue = "LATEST") ReviewSort sort,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ApiResponse.ok("Reviews retrieved", reviewService.reviews(userId(jwt), aladinItemId, sort, page, size));
	}

	@PostMapping("/albums/{aladinItemId}/reviews")
	@Operation(summary = "리뷰 작성")
	@SecurityRequirement(name = "bearerAuth")
	public ResponseEntity<ApiResponse<ReviewMutationResponse>> createReview(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Long aladinItemId,
			@Valid @RequestBody CreateReviewRequest request) {
		return ResponseEntity
				.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Review created", reviewService.create(userId(jwt), aladinItemId, request)));
	}

	@PatchMapping("/reviews/{reviewId}")
	@Operation(summary = "리뷰 수정")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<ReviewMutationResponse> updateReview(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable long reviewId,
			@Valid @RequestBody CreateReviewRequest request) {
		return ApiResponse.ok("Review updated", reviewService.update(userId(jwt), reviewId, request));
	}

	@DeleteMapping("/reviews/{reviewId}")
	@Operation(summary = "리뷰 삭제")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<Void> deleteReview(@AuthenticationPrincipal Jwt jwt, @PathVariable long reviewId) {
		reviewService.delete(userId(jwt), reviewId);
		return ApiResponse.ok("Review deleted", null);
	}

	@PutMapping("/reviews/{reviewId}/like")
	@Operation(summary = "리뷰 좋아요")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<ReviewLikeResponse> likeReview(@AuthenticationPrincipal Jwt jwt, @PathVariable long reviewId) {
		return ApiResponse.ok("Review liked", reviewService.like(userId(jwt), reviewId));
	}

	@DeleteMapping("/reviews/{reviewId}/like")
	@Operation(summary = "리뷰 좋아요 취소")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<ReviewLikeResponse> unlikeReview(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable long reviewId) {
		return ApiResponse.ok("Review unliked", reviewService.unlike(userId(jwt), reviewId));
	}

	@PostMapping("/reviews/{reviewId}/reports")
	@Operation(
			summary = "리뷰 신고",
			description = "신고한 리뷰는 신고자의 리뷰 목록에서 즉시 제외되고, 서로 다른 사용자 3명 이상이 신고하면 모든 사용자의 공개 리뷰 목록에서 숨겨진다. 같은 리뷰를 다시 신고하면 기존 신고를 반환한다.")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<ReviewReportResponse> reportReview(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable long reviewId,
			@Valid @RequestBody ReportReviewRequest request) {
		return ApiResponse.ok("Review reported", reviewReportService.report(userId(jwt), reviewId, request));
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
