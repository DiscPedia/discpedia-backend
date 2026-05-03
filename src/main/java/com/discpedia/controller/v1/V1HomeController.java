package com.discpedia.controller.v1;

import com.discpedia.dto.v1.ApiEnums.AlbumStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.V1HomeDtos.HomeAlbumResponse;
import com.discpedia.dto.v1.V1HomeDtos.HomeFavoriteArtistNewsResponse;
import com.discpedia.dto.v1.V1HomeDtos.HomeFeedResponse;
import com.discpedia.dto.v1.V1HomeDtos.HomeHeadlineResponse;
import com.discpedia.dto.v1.V1HomeDtos.HomeMarketAlbumResponse;
import com.discpedia.dto.v1.V1HomeDtos.HomeTrendingCommentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/home")
@Tag(name = "V1 Home", description = "클라이언트 홈 API 명세")
public class V1HomeController {

	@GetMapping
	@Operation(summary = "홈 피드 통합 조회")
	@SecurityRequirement(name = "bearerAuth")
	public ApiResponse<HomeFeedResponse> home(
			@RequestParam(defaultValue = "10") int newReleaseLimit,
			@RequestParam(defaultValue = "10") int marketLimit,
			@RequestParam(defaultValue = "10") int commentLimit,
			@RequestParam(defaultValue = "10") int artistNewsLimit) {
		return ApiResponse.ok("Home feed retrieved", sampleHomeFeed());
	}

	private static HomeFeedResponse sampleHomeFeed() {
		return new HomeFeedResponse(
				new HomeHeadlineResponse(
						AlbumStatus.PRE_ORDER,
						"한로로 -이상비행 LP 리프레스",
						"예약판매 오늘 14:00 시작!",
						101),
				List.of(new HomeAlbumResponse(
						201,
						"리스트 : 피아노 협주곡 1번 / 라벨 : 피아노 협주곡",
						"리스트",
						LocalDate.of(2026, 3, 31),
						MediaType.CD,
						AlbumStatus.NEW,
						"https://cdn.example.com/albums/201.jpg")),
				List.of(new HomeMarketAlbumResponse(
						301,
						"EP 3집 자몽살구클럽",
						"한로로",
						MediaType.CD,
						"https://cdn.example.com/albums/301.jpg",
						19000,
						6)),
				List.of(new HomeTrendingCommentResponse(
						401,
						302,
						"정규 4집 개화",
						"악뮤",
						"이리땅",
						5,
						"좋음, 좋음, 좋음!",
						1993,
						20,
						LocalDateTime.of(2026, 4, 5, 12, 0))),
				List.of(new HomeFavoriteArtistNewsResponse(
						501,
						1,
						"한로로",
						"한로로-자몽살구 클럽",
						"정규 1집 발매 예정",
						MediaType.LP,
						"관심 아티스트",
						101)));
	}
}
