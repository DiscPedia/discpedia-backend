package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionCreatedResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionItemDetailResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionItemResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionSummaryResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CreateCollectionRequest;
import com.discpedia.service.v1.V1CollectionService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/collections")
@Tag(name = "V1 Collections", description = "클라이언트 컬렉션 API 명세")
public class V1CollectionController {

	private final V1CollectionService collectionService;

	@GetMapping("/summary")
	@Operation(summary = "컬렉션 통계 조회")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<CollectionSummaryResponse> summary(@AuthenticationPrincipal Jwt jwt) {
		return ApiResponse.ok("Collection summary retrieved", collectionService.summary(userId(jwt)));
	}

	@GetMapping
	@Operation(summary = "내 컬렉션 목록")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<CollectionItemResponse>> collections(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(required = false) MediaType mediaType,
			@RequestParam(required = false) CollectionStatus status,
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort) {
		return ApiResponse.ok(
				"Collection items retrieved",
				collectionService.collections(userId(jwt), mediaType, status, q, page, size, sort));
	}

	@PostMapping
	@Operation(summary = "컬렉션 등록")
	@SecurityRequirement(name = "bearerAuth")
	public ResponseEntity<ApiResponse<CollectionCreatedResponse>> createCollection(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody CreateCollectionRequest request) {
		return ResponseEntity
				.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Collection item created", collectionService.create(userId(jwt), request)));
	}

	@GetMapping("/{collectionItemId}")
	@Operation(summary = "컬렉션 상세")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<CollectionItemDetailResponse> collection(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable long collectionItemId) {
		return ApiResponse.ok("Collection item detail retrieved", collectionService.detail(userId(jwt), collectionItemId));
	}

	@PatchMapping("/{collectionItemId}")
	@Operation(summary = "컬렉션 수정")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<CollectionItemDetailResponse> updateCollection(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable long collectionItemId,
			@Valid @RequestBody CreateCollectionRequest request) {
		return ApiResponse.ok("Collection item detail retrieved", collectionService.update(userId(jwt), collectionItemId, request));
	}

	@DeleteMapping("/{collectionItemId}")
	@Operation(summary = "컬렉션 삭제")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<Void> deleteCollection(@AuthenticationPrincipal Jwt jwt, @PathVariable long collectionItemId) {
		collectionService.delete(userId(jwt), collectionItemId);
		return ApiResponse.ok("Collection item deleted", null);
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
