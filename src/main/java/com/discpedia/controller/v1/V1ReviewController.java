package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiEnums.ReviewSort;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1ReviewDtos.CreateReviewRequest;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewMutationResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewResponse;
import com.discpedia.dto.v1.V1ReviewDtos.ReviewWriterResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "V1 Reviews", description = "클라이언트 리뷰 API 명세")
public class V1ReviewController {

	@GetMapping("/albums/{albumId}/reviews")
	@Operation(summary = "음반 리뷰 목록")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<ReviewResponse>> reviews(
			@PathVariable long albumId,
			@RequestParam(defaultValue = "LATEST") ReviewSort sort,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ApiResponse.ok(
				"Reviews retrieved",
				new PageResponse<>(List.of(sampleReview()), page, size, 3, 1, false));
	}

	@PostMapping("/albums/{albumId}/reviews")
	@Operation(summary = "리뷰 작성")
	@SecurityRequirement(name = "bearerAuth")
	public ResponseEntity<ApiResponse<ReviewMutationResponse>> createReview(
			@PathVariable long albumId,
			@Valid @RequestBody CreateReviewRequest request) {
		ReviewMutationResponse data = new ReviewMutationResponse(
				10,
				albumId,
				request.rating(),
				request.content(),
				LocalDateTime.of(2026, 5, 3, 12, 0));
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Review created", data));
	}

	@PatchMapping("/reviews/{reviewId}")
	@Operation(summary = "리뷰 수정")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<ReviewMutationResponse> updateReview(
			@PathVariable long reviewId,
			@Valid @RequestBody CreateReviewRequest request) {
		return ApiResponse.ok(
				"Review updated",
				new ReviewMutationResponse(reviewId, 201, request.rating(), request.content(), LocalDateTime.of(2026, 5, 3, 12, 0)));
	}

	@DeleteMapping("/reviews/{reviewId}")
	@Operation(summary = "리뷰 삭제")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<Void> deleteReview(@PathVariable long reviewId) {
		return ApiResponse.ok("Review deleted", null);
	}

	private static ReviewResponse sampleReview() {
		return new ReviewResponse(
				1,
				new ReviewWriterResponse("user-1", "음악매니아", "음"),
				5.0,
				"음질이 너무 좋네요. 역시 명반입니다. 꼭 들어보세요!",
				1993,
				0,
				LocalDateTime.of(2026, 4, 5, 12, 0));
	}
}
