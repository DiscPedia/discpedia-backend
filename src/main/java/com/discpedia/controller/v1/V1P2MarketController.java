package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.P2ApiEnums.MarketMoverDirection;
import com.discpedia.dto.v1.P2ApiEnums.MarketMoverPeriod;
import com.discpedia.dto.v1.P2ApiEnums.MarketPeriod;
import com.discpedia.dto.v1.V1P2MarketDtos.CreatePriceAlertRequest;
import com.discpedia.dto.v1.V1P2MarketDtos.MarketMoverResponse;
import com.discpedia.dto.v1.V1P2MarketDtos.MarketPriceHistoryResponse;
import com.discpedia.dto.v1.V1P2MarketDtos.PriceAlertResponse;
import com.discpedia.dto.v1.V1P2MarketDtos.UpdatePriceAlertRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import com.discpedia.service.v1.V1MarketPriceService;
import com.discpedia.service.v1.V1PriceAlertService;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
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
@RequestMapping(value = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "V1 P2 Market", description = "중고 음반 시세와 가격 알림")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class V1P2MarketController {

	private final V1MarketPriceService marketPrices;
	private final V1PriceAlertService priceAlerts;

	@GetMapping("/albums/{albumId}/market-prices")
	@Operation(summary = "음반 시세 이력/차트 조회", description = "저장된 일별 중고 시세를 날짜순으로 조회합니다.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "시세 이력", useReturnTypeSchema = true)
	public ApiResponse<MarketPriceHistoryResponse> marketPrices(
			@PathVariable Long albumId,
			@RequestParam(defaultValue = "WEEK") MarketPeriod period) {
		return ApiResponse.ok("Market price history retrieved", marketPrices.history(albumId, period));
	}

	@GetMapping("/me/price-alerts")
	@Operation(summary = "내 시세 알림 조건 목록", description = "본인의 조건을 최근 수정순으로 조회합니다.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true)
	public ApiResponse<PageResponse<PriceAlertResponse>> priceAlerts(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(required = false) Boolean active,
			@RequestParam(defaultValue = "0") @Schema(minimum = "0") int page,
			@RequestParam(defaultValue = "20") @Schema(minimum = "1", maximum = "50") int size) {
		return ApiResponse.ok("Price alerts retrieved",
				priceAlerts.list(Long.parseLong(jwt.getSubject()), active, page, size));
	}

	@PostMapping("/albums/{albumId}/price-alerts")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "501", description = P2ApiContract.DESCRIPTION,
			content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiResponse.class),
					examples = @ExampleObject(value = P2ApiContract.ERROR_EXAMPLE)))
	@Operation(summary = P2ApiContract.STATUS + " 시세 알림 조건 등록", description = P2ApiContract.DESCRIPTION + " 목표가 또는 변동률 조건.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<PriceAlertResponse> createPriceAlert(
			@PathVariable Long albumId, @RequestBody CreatePriceAlertRequest request) {
		throw P2ApiContract.notImplemented();
	}

	@PatchMapping("/price-alerts/{priceAlertId}")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "501", description = P2ApiContract.DESCRIPTION,
			content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiResponse.class),
					examples = @ExampleObject(value = P2ApiContract.ERROR_EXAMPLE)))
	@Operation(summary = P2ApiContract.STATUS + " 시세 알림 조건 수정", description = P2ApiContract.DESCRIPTION + " 보낸 필드만 변경 예정.")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<PriceAlertResponse> updatePriceAlert(
			@PathVariable Long priceAlertId, @RequestBody UpdatePriceAlertRequest request) {
		throw P2ApiContract.notImplemented();
	}

	@DeleteMapping("/price-alerts/{priceAlertId}")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "501", description = P2ApiContract.DESCRIPTION,
			content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiResponse.class),
					examples = @ExampleObject(value = P2ApiContract.ERROR_EXAMPLE)))
	@Operation(summary = P2ApiContract.STATUS + " 시세 알림 조건 삭제", description = P2ApiContract.DESCRIPTION)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답: data=null", useReturnTypeSchema = true)
	public ApiResponse<Void> deletePriceAlert(@PathVariable Long priceAlertId) {
		throw P2ApiContract.notImplemented();
	}

	@GetMapping("/market/movers")
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "501", description = P2ApiContract.DESCRIPTION,
			content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiResponse.class),
					examples = @ExampleObject(value = P2ApiContract.ERROR_EXAMPLE)))
	@Operation(summary = P2ApiContract.STATUS + " 시세 급등/급락 음반 목록", description = P2ApiContract.DESCRIPTION)
	@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "구현 예정 응답", useReturnTypeSchema = true)
	public ApiResponse<PageResponse<MarketMoverResponse>> marketMovers(
			@RequestParam(defaultValue = "RISE") MarketMoverDirection direction,
			@RequestParam(defaultValue = "WEEK") MarketMoverPeriod period,
			@RequestParam(required = false) MusicGenre genre,
			@RequestParam(defaultValue = "0") @Schema(minimum = "0") int page,
			@RequestParam(defaultValue = "20") @Schema(minimum = "1", maximum = "50") int size) {
		throw P2ApiContract.notImplemented();
	}
}
