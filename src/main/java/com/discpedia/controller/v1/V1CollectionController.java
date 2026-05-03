package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionAlbumDetailResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionAlbumResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionCountsResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionCreatedResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionItemDetailResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionItemResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionMarketValueResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionSummaryResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CreateCollectionRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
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
@RequestMapping("/api/v1/collections")
@Tag(name = "V1 Collections", description = "클라이언트 컬렉션 API 명세")
public class V1CollectionController {

	@GetMapping("/summary")
	@Operation(summary = "컬렉션 통계 조회")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<CollectionSummaryResponse> summary() {
		return ApiResponse.ok(
				"Collection summary retrieved",
				new CollectionSummaryResponse(1274000, new CollectionCountsResponse(25, 18, 7, 5, 18)));
	}

	@GetMapping
	@Operation(summary = "내 컬렉션 목록")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<PageResponse<CollectionItemResponse>> collections(
			@RequestParam(required = false) MediaType mediaType,
			@RequestParam(required = false) CollectionStatus status,
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort) {
		return ApiResponse.ok(
				"Collection items retrieved",
				new PageResponse<>(List.of(sampleCollectionItem()), page, size, 25, 2, true));
	}

	@PostMapping
	@Operation(summary = "컬렉션 등록")
	@SecurityRequirement(name = "bearerAuth")
	public ResponseEntity<ApiResponse<CollectionCreatedResponse>> createCollection(
			@Valid @RequestBody CreateCollectionRequest request) {
		return ResponseEntity
				.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Collection item created", new CollectionCreatedResponse(1001)));
	}

	@GetMapping("/{collectionItemId}")
	@Operation(summary = "컬렉션 상세")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<CollectionItemDetailResponse> collection(@PathVariable long collectionItemId) {
		return ApiResponse.ok("Collection item detail retrieved", sampleCollectionDetail(collectionItemId));
	}

	@PatchMapping("/{collectionItemId}")
	@Operation(summary = "컬렉션 수정")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<CollectionItemDetailResponse> updateCollection(
			@PathVariable long collectionItemId,
			@Valid @RequestBody CreateCollectionRequest request) {
		return ApiResponse.ok("Collection item detail retrieved", sampleCollectionDetail(collectionItemId));
	}

	@DeleteMapping("/{collectionItemId}")
	@Operation(summary = "컬렉션 삭제")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<Void> deleteCollection(@PathVariable long collectionItemId) {
		return ApiResponse.ok("Collection item deleted", null);
	}

	private static CollectionItemResponse sampleCollectionItem() {
		return new CollectionItemResponse(
				1001,
				new CollectionAlbumResponse(
						201,
						"리스트 : 피아노 협주곡 1번 / 라벨 : 피아노 협주곡",
						"리스트",
						LocalDate.of(2026, 3, 31),
						MediaType.CD,
						"https://cdn.example.com/albums/201.jpg"),
				CollectionStatus.OWNED,
				AlbumCondition.SEALED,
				45000,
				55000,
				22.0,
				10000);
	}

	private static CollectionItemDetailResponse sampleCollectionDetail(long collectionItemId) {
		return new CollectionItemDetailResponse(
				collectionItemId,
				new CollectionAlbumDetailResponse(
						201,
						"리스트 : 피아노 협주곡 1번 / 라벨 : 피아노 협주곡",
						"리스트",
						LocalDate.of(2026, 3, 31),
						MediaType.CD,
						"음반>클래식>협주곡",
						"https://cdn.example.com/albums/201.jpg",
						25600),
				CollectionStatus.OWNED,
				AlbumCondition.SEALED,
				45000,
				LocalDate.of(2026, 4, 5),
				"알라딘",
				"너무너무 좋았다",
				new CollectionMarketValueResponse(55000, 22.0, 10000));
	}
}
