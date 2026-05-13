package com.discpedia.controller.v1;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.dto.aladin.AladinMusicReleaseItem;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import com.discpedia.dto.aladin.AladinUsedMusicItem;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.dto.spotify.SpotifyAlbumResponse;
import com.discpedia.dto.spotify.SpotifyArtistResponse;
import com.discpedia.dto.spotify.SpotifyArtistDetailResponse;
import com.discpedia.dto.spotify.SpotifyArtistSearchResponse;
import com.discpedia.dto.spotify.SpotifyImageResponse;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.ArtistEntity;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.NotificationEntity;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.SpotifyApiException;
import com.discpedia.repository.AladinMusicReleaseRepository;
import com.discpedia.repository.ArtistRepository;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.NotificationRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.aladin.AladinMusicReleaseClient;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import com.discpedia.service.spotify.SpotifyAlbumService;
import com.discpedia.service.spotify.SpotifyArtistService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class V1ClientApiIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private ArtistRepository artistRepository;

	@Autowired
	private AladinMusicReleaseRepository aladinMusicReleaseRepository;

	@Autowired
	private CollectionItemRepository collectionItemRepository;

	@Autowired
	private ReviewRepository reviewRepository;

	@Autowired
	private NotificationRepository notificationRepository;

	@MockitoBean
	private AladinUsedMusicClient aladinUsedMusicClient;

	@MockitoBean
	private AladinMusicReleaseClient aladinMusicReleaseClient;

	@MockitoBean
	private SpotifyAlbumService spotifyAlbumService;

	@MockitoBean
	private SpotifyArtistService spotifyArtistService;

	@Test
	void clientApiDomainEndpointsUsePersistedData() throws Exception {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"integration-user",
				"user@example.com",
				"통합사용자",
				"https://example.com/user.png"));
		ArtistEntity artist = artistRepository.save(ArtistEntity.create("검정치마", "검정치마", "G"));
		String spotifyAlbumId = "spotify-album-team-baby";
		ReviewEntity review = reviewRepository.save(ReviewEntity.create(
				user,
				spotifyAlbumId,
				"Team Baby",
				"검정치마",
				"https://example.com/team-baby.jpg",
				4.5,
				"오래 듣는 음반"));
		CollectionItemEntity item = collectionItemRepository.save(CollectionItemEntity.create(
				user,
				111222333L,
				"Team Baby LP",
				"검정치마",
				"2026-05-13",
				MediaType.LP,
				"음반>가요>LP",
				"https://example.com/new-release.jpg",
				55000,
				39000,
				com.discpedia.dto.v1.ApiEnums.CollectionStatus.OWNED,
				com.discpedia.dto.v1.ApiEnums.AlbumCondition.SEALED,
				45000,
				LocalDate.of(2026, 5, 1),
				"알라딘",
				"초판"));
		NotificationEntity notification = notificationRepository.save(NotificationEntity.create(
				user,
				"FAVORITE_ARTIST_RELEASE",
				"검정치마 신보",
				"관심 아티스트 소식",
				"ALBUM",
				111222333L));
		var newRelease = aladinMusicReleaseRepository.save(new AladinMusicReleaseItem(
				"Team Baby LP",
				"https://example.com/new-release",
				"검정치마",
				"2026-05-13",
				"신보 설명",
				null,
				"9790000000001",
				111222333L,
				39000,
				55000,
				"MUSIC",
				"",
				0,
				"https://example.com/new-release.jpg",
				1,
				"음반>가요>LP",
				"알라딘(디폴트)",
				0,
				false,
				true,
				0,
				null,
				null,
				null).toEntity(null, true));
		AladinUsedMusicResponse usedMusicResponse = new AladinUsedMusicResponse(
				1,
				1,
				10,
				List.of(new AladinUsedMusicItem(
						"[중고] Team Baby LP",
						"https://example.com/used",
						"검정치마",
						"2026-05-13",
						"",
						"U123",
						"",
						393132321L,
						39000,
						55000,
						"USED",
						"",
						0,
						"https://example.com/used.jpg",
						1,
						"중고샵>음반>LP>가요",
						"알라딘(디폴트)",
						0,
						false,
						0,
						new ObjectMapper().readTree("""
								{
								  "usedType": "userUsed",
								  "usedList": {
								    "userUsed": {
								      "minPrice": 39000
								    }
								  }
								}
								"""))));
		when(aladinUsedMusicClient.fetchLatestUsedMusic(1, 10)).thenReturn(usedMusicResponse);
		when(aladinUsedMusicClient.fetchLatestUsedMusic(1, 20)).thenReturn(usedMusicResponse);
		when(aladinUsedMusicClient.fetchUsedMusicDetail(393132321L)).thenReturn(usedMusicResponse);
		when(aladinMusicReleaseClient.fetchMusicReleaseDetail(111222333L))
				.thenReturn(new AladinMusicReleaseResponse(List.of(new AladinMusicReleaseItem(
						"Team Baby LP",
						"https://example.com/new-release",
						"검정치마",
						"2026-05-13",
						"신보 설명",
						null,
						"9790000000001",
						111222333L,
						39000,
						55000,
						"MUSIC",
						"",
						0,
						"https://example.com/new-release.jpg",
						1,
						"음반>가요>LP",
						"알라딘(디폴트)",
						31,
						false,
						true,
						0,
						null,
						null,
						new ObjectMapper().readTree("""
								{
								  "subTitle": "Gatefold"
								}
								""")))));
		when(spotifyAlbumService.getAlbum(spotifyAlbumId, null))
				.thenReturn(new SpotifyAlbumResponse(
						spotifyAlbumId,
						"Team Baby",
						"album",
						12,
						"2017-05-30",
						"day",
						"https://open.spotify.com/album/" + spotifyAlbumId,
						"spotify:album:" + spotifyAlbumId,
						List.of(new SpotifyImageResponse("https://example.com/team-baby.jpg", 640, 640)),
						List.of(new SpotifyArtistResponse(
								"spotify-artist-team-baby",
								"검정치마",
								"https://open.spotify.com/artist/spotify-artist-team-baby",
								"spotify:artist:spotify-artist-team-baby"))));
		when(spotifyArtistService.searchArtists("검정치마", null, 20, 0))
				.thenReturn(new SpotifyArtistSearchResponse(
						20,
						0,
						1,
						null,
						null,
						List.of(new SpotifyArtistDetailResponse(
								"spotify-artist-1",
								"검정치마",
								"https://open.spotify.com/artist/spotify-artist-1",
								"https://api.spotify.com/v1/artists/spotify-artist-1",
								"spotify:artist:spotify-artist-1",
								List.of(new SpotifyImageResponse("https://i.scdn.co/image/artist", 640, 640)),
								List.of("k-indie"),
								70,
								100000))));

		mockMvc.perform(get("/api/v1/artists").param("q", "검정치마").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].id").value("spotify-artist-1"))
				.andExpect(jsonPath("$.items[0].name").value("검정치마"))
				.andExpect(jsonPath("$.items[0].spotifyUrl").value("https://open.spotify.com/artist/spotify-artist-1"));

		mockMvc.perform(put("/api/v1/me/favorite-artists")
						.with(jwtFor(user))
						.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
						.content("""
								{
								  "artistIds": [%d],
								  "completeOnboarding": true
								}
								""".formatted(artist.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.onboardingCompleted").value(true));

		mockMvc.perform(get("/api/v1/albums/{albumId}", spotifyAlbumId).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.albumId").value(spotifyAlbumId))
				.andExpect(jsonPath("$.data.name").value("Team Baby"))
				.andExpect(jsonPath("$.data.reviewSummary.ratingCount").value(1));

		mockMvc.perform(get("/api/v1/collections/summary").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.counts.total").value(1));

		mockMvc.perform(get("/api/v1/collections/{collectionItemId}", item.getId()).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.collectionItemId").value(item.getId()))
				.andExpect(jsonPath("$.data.album.aladinItemId").value(111222333L));

		mockMvc.perform(get("/api/v1/albums/{albumId}/reviews", spotifyAlbumId).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].reviewId").value(review.getId()))
				.andExpect(jsonPath("$.data.items[0].likeCount").value(0))
				.andExpect(jsonPath("$.data.items[0].likedByMe").value(false));

		mockMvc.perform(patch("/api/v1/reviews/{reviewId}", review.getId())
						.with(jwtFor(user))
						.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
						.content("""
								{
								  "rating": 5.0,
								  "content": "업데이트된 리뷰"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.rating").value(5.0));

		mockMvc.perform(get("/api/v1/me/reviews").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].reviewId").value(review.getId()))
				.andExpect(jsonPath("$.data.items[0].album.albumId").value(spotifyAlbumId));

		mockMvc.perform(get("/api/v1/new-releases").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("New releases retrieved"))
				.andExpect(jsonPath("$.data.items[0].newReleaseId").value(newRelease.getId()))
				.andExpect(jsonPath("$.data.items[0].aladinItemId").value(111222333L))
				.andExpect(jsonPath("$.data.items[0].title").value("Team Baby LP"))
				.andExpect(jsonPath("$.data.items[0].mediaType").value("LP"));

		mockMvc.perform(get("/api/v1/new-releases/{aladinItemId}", 111222333L).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("New release detail retrieved"))
				.andExpect(jsonPath("$.data.aladinItemId").value(111222333L))
				.andExpect(jsonPath("$.data.title").value("Team Baby LP"))
				.andExpect(jsonPath("$.data.artistName").value("검정치마"))
				.andExpect(jsonPath("$.data.mediaType").value("LP"))
				.andExpect(jsonPath("$.data.description").value("신보 설명"))
				.andExpect(jsonPath("$.data.subInfo.subTitle").value("Gatefold"));

		mockMvc.perform(get("/api/v1/portfolio/report").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalValue").value(45000))
				.andExpect(jsonPath("$.data.albumCount").value(1))
				.andExpect(jsonPath("$.data.genreDistribution[0].genre").value("음반>가요>LP"))
				.andExpect(jsonPath("$.data.genreDistribution[0].label").value("LP"))
				.andExpect(jsonPath("$.data.genreDistribution[0].ratio").value(100.0));

		mockMvc.perform(get("/api/v1/market/albums").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].aladinItemId").value(393132321L))
				.andExpect(jsonPath("$.data.items[0].usedPrice").value(39000));

		mockMvc.perform(get("/api/v1/market/albums/{aladinItemId}", 393132321L).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Market album detail retrieved"))
				.andExpect(jsonPath("$.data.aladinItemId").value(393132321L))
				.andExpect(jsonPath("$.data.usedPrice").value(39000))
				.andExpect(jsonPath("$.data.subInfo.usedType").value("userUsed"));

		mockMvc.perform(get("/api/v1/notifications").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].notificationId").value(notification.getId()));

		mockMvc.perform(patch("/api/v1/notifications/{notificationId}/read", notification.getId()).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.read").value(true));

		mockMvc.perform(delete("/api/v1/reviews/{reviewId}", review.getId()).with(jwtFor(user)))
				.andExpect(status().isOk());
	}

	@Test
	void reviewLikeEndpointsAreIdempotentAndIncludedInReviewList() throws Exception {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"review-like-user",
				"like-user@example.com",
				"좋아요사용자",
				"https://example.com/like-user.png"));
		ArtistEntity artist = artistRepository.save(ArtistEntity.create("새소년", "Se So Neon", "S"));
		String spotifyAlbumId = "spotify-album-nonadaptation";
		ReviewEntity review = reviewRepository.save(ReviewEntity.create(
				user,
				spotifyAlbumId,
				"비적응",
				artist.getName(),
				"https://example.com/nonadaptation.jpg",
				5.0,
				"계속 듣게 되는 음반"));

		mockMvc.perform(put("/api/v1/reviews/{reviewId}/like", review.getId()).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.reviewId").value(review.getId()))
				.andExpect(jsonPath("$.data.likeCount").value(1))
				.andExpect(jsonPath("$.data.likedByMe").value(true));

		mockMvc.perform(put("/api/v1/reviews/{reviewId}/like", review.getId()).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.likeCount").value(1))
				.andExpect(jsonPath("$.data.likedByMe").value(true));

		mockMvc.perform(get("/api/v1/albums/{albumId}/reviews", spotifyAlbumId).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].reviewId").value(review.getId()))
				.andExpect(jsonPath("$.data.items[0].likeCount").value(1))
				.andExpect(jsonPath("$.data.items[0].likedByMe").value(true));

		mockMvc.perform(delete("/api/v1/reviews/{reviewId}/like", review.getId()).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.likeCount").value(0))
				.andExpect(jsonPath("$.data.likedByMe").value(false));

		mockMvc.perform(delete("/api/v1/reviews/{reviewId}/like", review.getId()).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.likeCount").value(0))
				.andExpect(jsonPath("$.data.likedByMe").value(false));

		mockMvc.perform(get("/api/v1/albums/{albumId}/reviews", spotifyAlbumId).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].likeCount").value(0))
				.andExpect(jsonPath("$.data.items[0].likedByMe").value(false));
	}

	@Test
	void createsCollectionItemFromAladinItemLookupSnapshot() throws Exception {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"collection-create-user",
				"collection-create@example.com",
				"컬렉션사용자",
				null));
		when(aladinMusicReleaseClient.fetchMusicReleaseDetail(222333444L))
				.thenReturn(new AladinMusicReleaseResponse(List.of(new AladinMusicReleaseItem(
						"New Jeans 1st EP CD",
						"https://example.com/aladin-product",
						"NewJeans",
						"2026-05-13",
						"상품 설명",
						null,
						"9790000000002",
						222333444L,
						19000,
						22000,
						"MUSIC",
						"",
						0,
						"https://example.com/newjeans.jpg",
						1,
						"음반>가요>CD",
						"알라딘(디폴트)",
						31,
						false,
						true,
						0,
						null,
						null,
						null))));

		mockMvc.perform(post("/api/v1/collections")
						.with(jwtFor(user))
						.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
						.content("""
								{
								  "aladinItemId": 222333444,
								  "status": "OWNED",
								  "condition": "SEALED",
								  "purchasePrice": 18000,
								  "purchaseDate": "2026-05-13",
								  "purchasePlace": "알라딘",
								  "memo": "예약 구매"
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.collectionItemId").exists());

		mockMvc.perform(get("/api/v1/collections").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].album.aladinItemId").value(222333444L))
				.andExpect(jsonPath("$.data.items[0].album.title").value("New Jeans 1st EP CD"))
				.andExpect(jsonPath("$.data.items[0].album.mediaType").value("CD"))
				.andExpect(jsonPath("$.data.items[0].currentEstimatedPrice").value(19000));
	}

	@Test
	void createsReviewForSpotifyAlbumAndRejectsDuplicateOrMissingAlbum() throws Exception {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"review-create-user",
				"review-create@example.com",
				"리뷰사용자",
				null));
		when(spotifyAlbumService.getAlbum("spotify-album-review", null))
				.thenReturn(new SpotifyAlbumResponse(
						"spotify-album-review",
						"OK Computer",
						"album",
						12,
						"1997-05-28",
						"day",
						"https://open.spotify.com/album/spotify-album-review",
						"spotify:album:spotify-album-review",
						List.of(new SpotifyImageResponse("https://example.com/ok-computer.jpg", 640, 640)),
						List.of(new SpotifyArtistResponse(
								"spotify-artist-radiohead",
								"Radiohead",
								"https://open.spotify.com/artist/spotify-artist-radiohead",
								"spotify:artist:spotify-artist-radiohead"))));
		when(spotifyAlbumService.getAlbum("missing-spotify-album", null))
				.thenThrow(new SpotifyApiException(HttpStatus.NOT_FOUND, "Spotify album not found"));

		mockMvc.perform(post("/api/v1/albums/{albumId}/reviews", "spotify-album-review")
						.with(jwtFor(user))
						.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
						.content("""
								{
								  "rating": 4.5,
								  "content": "처음 입문하기 좋은 앨범"
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.albumId").value("spotify-album-review"));

		mockMvc.perform(post("/api/v1/albums/{albumId}/reviews", "spotify-album-review")
						.with(jwtFor(user))
						.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
						.content("""
								{
								  "rating": 4.0,
								  "content": "중복 리뷰"
								}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.data.errorCode").value("REVIEW_ALREADY_EXISTS"));

		mockMvc.perform(post("/api/v1/albums/{albumId}/reviews", "missing-spotify-album")
						.with(jwtFor(user))
						.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
						.content("""
								{
								  "rating": 4.0,
								  "content": "없는 앨범"
								}
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.data.errorCode").value("ALBUM_NOT_FOUND"));
	}

	@Test
	void reviewLikeEndpointsReturnNotFoundForMissingReview() throws Exception {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"missing-review-like-user",
				"missing-like-user@example.com",
				"없는리뷰사용자",
				null));

		mockMvc.perform(put("/api/v1/reviews/{reviewId}/like", 999999L).with(jwtFor(user)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.data.errorCode").value("REVIEW_NOT_FOUND"));

		mockMvc.perform(delete("/api/v1/reviews/{reviewId}/like", 999999L).with(jwtFor(user)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.data.errorCode").value("REVIEW_NOT_FOUND"));
	}

	private static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor jwtFor(UserEntity user) {
		return jwt().jwt(jwt -> jwt.subject(user.getId().toString()));
	}
}
