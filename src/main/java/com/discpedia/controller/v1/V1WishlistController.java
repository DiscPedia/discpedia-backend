package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.service.v1.V1CollectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/albums")
@Tag(name = "V1 Wishlists", description = "클라이언트 위시리스트 API 명세")
public class V1WishlistController {

	private final V1CollectionService collectionService;

	@DeleteMapping("/{albumId}/wishlist")
	@Operation(summary = "음반 위시리스트 저장 취소")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<Void> deleteWishlist(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable("albumId") Long aladinItemId) {
		collectionService.deleteWishlist(userId(jwt), aladinItemId);
		return ApiResponse.ok("Album wishlist deleted", null);
	}

	private static Long userId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
