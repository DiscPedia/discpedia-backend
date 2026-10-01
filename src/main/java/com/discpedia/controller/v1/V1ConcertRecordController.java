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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.MediaType;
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
@RequestMapping(value = "/api/v1/concert-records", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "V1 P2 Concert Records", description = P2ApiContract.DESCRIPTION)
@SecurityRequirement(name = "bearerAuth")
@ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(
		responseCode = "501", description = P2ApiContract.DESCRIPTION,
		content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiResponse.class),
				examples = @ExampleObject(value = P2ApiContract.ERROR_EXAMPLE))))
public class V1ConcertRecordController {

	@GetMapping
	@Operation(summary = P2ApiContract.STATUS + " 내 관람 타임라인", description = P2ApiContract.DESCRIPTION + " 관람일 내림차순. 본인 기록만 조회 예정.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<PageResponse<ConcertRecordResponse>> records(
			@RequestParam(required = false) @Schema(minimum = "1000", maximum = "9999") Integer year,
			@RequestParam(required = false) Long artistId,
			@RequestParam(defaultValue = "0") @Schema(minimum = "0") int page,
			@RequestParam(defaultValue = "20") @Schema(minimum = "1", maximum = "50") int size) {
		throw P2ApiContract.notImplemented();
	}

	@PostMapping
	@Operation(summary = P2ApiContract.STATUS + " 관람 기록 등록", description = P2ApiContract.DESCRIPTION + " 사용자 수동 입력.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<ConcertRecordDetailResponse> createRecord(@RequestBody CreateConcertRecordRequest request) {
		throw P2ApiContract.notImplemented();
	}

	@GetMapping("/{concertRecordId}")
	@Operation(summary = P2ApiContract.STATUS + " 관람 기록 상세", description = P2ApiContract.DESCRIPTION)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<ConcertRecordDetailResponse> record(@PathVariable Long concertRecordId) {
		throw P2ApiContract.notImplemented();
	}

	@PatchMapping("/{concertRecordId}")
	@Operation(summary = P2ApiContract.STATUS + " 관람 기록 수정", description = P2ApiContract.DESCRIPTION + " 기본 정보의 보낸 필드만 변경 예정.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<ConcertRecordDetailResponse> updateRecord(
			@PathVariable Long concertRecordId, @RequestBody UpdateConcertRecordRequest request) {
		throw P2ApiContract.notImplemented();
	}

	@DeleteMapping("/{concertRecordId}")
	@Operation(summary = P2ApiContract.STATUS + " 관람 기록 삭제", description = P2ApiContract.DESCRIPTION)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답: data=null", useReturnTypeSchema = true)
	public ApiResponse<Void> deleteRecord(@PathVariable Long concertRecordId) {
		throw P2ApiContract.notImplemented();
	}

	@PutMapping("/{concertRecordId}/review")
	@Operation(summary = P2ApiContract.STATUS + " 관람 후기 작성/수정", description = P2ApiContract.DESCRIPTION + " 후기 전체 교체 예정.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<ConcertReviewResponse> saveReview(
			@PathVariable Long concertRecordId, @RequestBody SaveConcertReviewRequest request) {
		throw P2ApiContract.notImplemented();
	}

	@DeleteMapping("/{concertRecordId}/review")
	@Operation(summary = P2ApiContract.STATUS + " 관람 후기 삭제", description = P2ApiContract.DESCRIPTION)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답: data=null", useReturnTypeSchema = true)
	public ApiResponse<Void> deleteReview(@PathVariable Long concertRecordId) {
		throw P2ApiContract.notImplemented();
	}

	@PutMapping("/{concertRecordId}/setlist")
	@Operation(summary = P2ApiContract.STATUS + " 셋리스트 저장/전체 교체", description = P2ApiContract.DESCRIPTION + " 빈 배열은 전체 삭제 예정.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<List<SetlistTrack>> saveSetlist(
			@PathVariable Long concertRecordId, @RequestBody SaveSetlistRequest request) {
		throw P2ApiContract.notImplemented();
	}
}
