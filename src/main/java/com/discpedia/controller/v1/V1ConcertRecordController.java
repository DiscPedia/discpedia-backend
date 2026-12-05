package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1ConcertRecordDtos.ConcertRecordDetailResponse;
import com.discpedia.dto.v1.V1ConcertRecordDtos.ConcertRecordResponse;
import com.discpedia.dto.v1.V1ConcertRecordDtos.ConcertReviewResponse;
import com.discpedia.dto.v1.V1ConcertRecordDtos.CreateConcertRecordRequest;
import com.discpedia.dto.v1.V1ConcertRecordDtos.SaveConcertReviewRequest;
import com.discpedia.dto.v1.V1ConcertRecordDtos.SaveSetlistRequest;
import com.discpedia.dto.v1.V1ConcertRecordDtos.SetlistTrack;
import com.discpedia.dto.v1.V1ConcertRecordDtos.UpdateConcertRecordRequest;
import com.discpedia.service.v1.V1ConcertRecordService;
import com.discpedia.service.v1.V1ConcertReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import tools.jackson.databind.JsonNode;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/concert-records", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "V1 P2 Concert Records", description = "내 공연 관람 기록 API")
@SecurityRequirement(name = "bearerAuth")
public class V1ConcertRecordController {

	private final V1ConcertRecordService concertRecordService;
	private final V1ConcertReviewService concertReviewService;

	@GetMapping
	@Operation(summary = "내 관람 타임라인", description = "본인 기록을 공연 날짜 내림차순으로 조회합니다.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
	public ApiResponse<PageResponse<ConcertRecordResponse>> records(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "0") @Schema(minimum = "0") int page,
			@RequestParam(defaultValue = "20") @Schema(minimum = "1", maximum = "50") int size) {
		return ApiResponse.ok("Concert records retrieved", concertRecordService.list(userId(jwt), page, size));
	}

	@PostMapping
	@Operation(summary = "관람 기록 등록", description = "공연 정보를 직접 입력합니다.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", useReturnTypeSchema = true)
	public ResponseEntity<ApiResponse<ConcertRecordDetailResponse>> createRecord(
			@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateConcertRecordRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Concert record created", concertRecordService.create(userId(jwt), request)));
	}

	@GetMapping("/{concertRecordId}")
	@Operation(summary = "관람 기록 상세")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
	public ApiResponse<ConcertRecordDetailResponse> record(
			@AuthenticationPrincipal Jwt jwt, @PathVariable long concertRecordId) {
		return ApiResponse.ok("Concert record retrieved", concertRecordService.detail(userId(jwt), concertRecordId));
	}

	@PatchMapping("/{concertRecordId}")
	@Operation(summary = "관람 기록 수정", description = "보낸 필드만 변경하며 선택 필드의 null은 값을 삭제합니다.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
	public ApiResponse<ConcertRecordDetailResponse> updateRecord(
			@AuthenticationPrincipal Jwt jwt, @PathVariable long concertRecordId,
			@io.swagger.v3.oas.annotations.parameters.RequestBody(
					content = @Content(schema = @Schema(implementation = UpdateConcertRecordRequest.class)))
			@RequestBody JsonNode request) {
		return ApiResponse.ok("Concert record updated", concertRecordService.update(userId(jwt), concertRecordId, request));
	}

	@DeleteMapping("/{concertRecordId}")
	@Operation(summary = "관람 기록 삭제", description = "후기와 셋리스트도 함께 삭제합니다.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
	public ApiResponse<Void> deleteRecord(@AuthenticationPrincipal Jwt jwt, @PathVariable long concertRecordId) {
		concertRecordService.delete(userId(jwt), concertRecordId);
		return ApiResponse.ok("Concert record deleted", null);
	}

	@PutMapping("/{concertRecordId}/review")
	@Operation(summary = "관람 후기 작성/수정", description = "관람 완료 기록의 후기를 작성하거나 전체 교체합니다.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
	public ApiResponse<ConcertReviewResponse> saveReview(
			@AuthenticationPrincipal Jwt jwt, @PathVariable long concertRecordId,
			@Valid @RequestBody SaveConcertReviewRequest request) {
		return ApiResponse.ok("Concert review saved", concertReviewService.save(userId(jwt), concertRecordId, request));
	}

	@DeleteMapping("/{concertRecordId}/review")
	@Operation(summary = "관람 후기 삭제", description = "관람 완료 기록의 후기를 삭제하며 반복 요청도 성공합니다.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
	public ApiResponse<Void> deleteReview(@AuthenticationPrincipal Jwt jwt, @PathVariable long concertRecordId) {
		concertReviewService.delete(userId(jwt), concertRecordId);
		return ApiResponse.ok("Concert review deleted", null);
	}

	@PutMapping("/{concertRecordId}/setlist")
	@Operation(summary = P2ApiContract.STATUS + " 셋리스트 저장/전체 교체", description = P2ApiContract.DESCRIPTION + " 빈 배열은 전체 삭제 예정.")
	@ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "501", description = P2ApiContract.DESCRIPTION,
			content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiResponse.class),
					examples = @ExampleObject(value = P2ApiContract.ERROR_EXAMPLE))))
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<List<SetlistTrack>> saveSetlist(
			@PathVariable Long concertRecordId, @RequestBody SaveSetlistRequest request) {
		throw P2ApiContract.notImplemented();
	}

	private static long userId(Jwt jwt) {
		return Long.parseLong(jwt.getSubject());
	}
}
