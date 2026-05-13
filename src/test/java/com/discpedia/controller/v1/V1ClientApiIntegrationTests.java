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
import com.discpedia.dto.spotify.SpotifyArtistDetailResponse;
import com.discpedia.dto.spotify.SpotifyArtistSearchResponse;
import com.discpedia.dto.spotify.SpotifyImageResponse;
import com.discpedia.dto.v1.ApiEnums.AlbumStatus;
import com.discpedia.dto.v1.ApiEnums.Genre;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.AlbumEntity;
import com.discpedia.entity.ArtistEntity;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.NotificationEntity;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.AlbumRepository;
import com.discpedia.repository.AladinMusicReleaseRepository;
import com.discpedia.repository.ArtistRepository;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.NotificationRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.aladin.AladinMusicReleaseClient;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import com.discpedia.service.spotify.SpotifyArtistService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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
	private AlbumRepository albumRepository;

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
		AlbumEntity album = albumRepository.save(AlbumEntity.create(
				"Team Baby",
				artist,
				LocalDate.of(2017, 5, 30),
				MediaType.LP,
				Genre.INDIE_ROCK,
				AlbumStatus.NORMAL,
				"https://example.com/team-baby.jpg",
				55000,
				42000,
				"음반>가요>인디",
				"2 LP\nGatefold"));
		ReviewEntity review = reviewRepository.save(ReviewEntity.create(user, album, 4.5, "오래 듣는 음반"));
		CollectionItemEntity item = collectionItemRepository.save(CollectionItemEntity.create(
				user,
				album,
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
				album.getId()));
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

		mockMvc.perform(get("/api/v1/albums/{albumId}", album.getId()).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.albumId").value(album.getId()))
				.andExpect(jsonPath("$.data.collectionState.inCollection").value(true));

		mockMvc.perform(get("/api/v1/collections/summary").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.counts.total").value(1));

		mockMvc.perform(get("/api/v1/collections/{collectionItemId}", item.getId()).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.collectionItemId").value(item.getId()));

		mockMvc.perform(get("/api/v1/albums/{albumId}/reviews", album.getId()).with(jwtFor(user)))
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
				.andExpect(jsonPath("$.data.items[0].reviewId").value(review.getId()));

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
				.andExpect(jsonPath("$.data.albumCount").value(1));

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
		AlbumEntity album = albumRepository.save(AlbumEntity.create(
				"비적응",
				artist,
				LocalDate.of(2020, 2, 18),
				MediaType.CD,
				Genre.INDIE_ROCK,
				AlbumStatus.NORMAL,
				"https://example.com/nonadaptation.jpg",
				22000,
				18000,
				"음반>가요>인디",
				"1 CD"));
		ReviewEntity review = reviewRepository.save(ReviewEntity.create(user, album, 5.0, "계속 듣게 되는 음반"));

		mockMvc.perform(put("/api/v1/reviews/{reviewId}/like", review.getId()).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.reviewId").value(review.getId()))
				.andExpect(jsonPath("$.data.likeCount").value(1))
				.andExpect(jsonPath("$.data.likedByMe").value(true));

		mockMvc.perform(put("/api/v1/reviews/{reviewId}/like", review.getId()).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.likeCount").value(1))
				.andExpect(jsonPath("$.data.likedByMe").value(true));

		mockMvc.perform(get("/api/v1/albums/{albumId}/reviews", album.getId()).with(jwtFor(user)))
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

		mockMvc.perform(get("/api/v1/albums/{albumId}/reviews", album.getId()).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].likeCount").value(0))
				.andExpect(jsonPath("$.data.items[0].likedByMe").value(false));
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
