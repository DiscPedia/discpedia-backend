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
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.ArtistEntity;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.AladinMusicReleaseRepository;
import com.discpedia.repository.ArtistRepository;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.aladin.AladinAlbumClient;
import com.discpedia.service.aladin.AladinMusicReleaseClient;
import com.discpedia.service.aladin.AladinUsedMusicClient;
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
	private AladinMusicReleaseRepository aladinMusicReleaseRepository;

	@Autowired
	private CollectionItemRepository collectionItemRepository;

	@Autowired
	private ReviewRepository reviewRepository;

	@MockitoBean
	private AladinUsedMusicClient aladinUsedMusicClient;

	@MockitoBean
	private AladinMusicReleaseClient aladinMusicReleaseClient;

	@MockitoBean
	private AladinAlbumClient aladinAlbumClient;

	@Test
	void clientApiDomainEndpointsUsePersistedData() throws Exception {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"integration-user",
				"user@example.com",
				"통합사용자",
				"https://example.com/user.png"));
		ArtistEntity artist = artistRepository.save(ArtistEntity.create("검정치마", "검정치마", "G"));
		artistRepository.save(ArtistEntity.create("000 Default Artist", "000 Default Artist", "D"));
		long aladinAlbumId = 111222333L;
		ReviewEntity review = reviewRepository.save(ReviewEntity.create(
				user,
				aladinAlbumId,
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
		AladinUsedMusicResponse albumUsedMusicResponse = new AladinUsedMusicResponse(
				1,
				1,
				1,
				List.of(new AladinUsedMusicItem(
						"[중고] Team Baby LP",
						"https://example.com/used",
						"검정치마",
						"2026-05-13",
						"",
						"U123",
						"",
						aladinAlbumId,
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
		when(aladinUsedMusicClient.fetchUsedMusicDetail(aladinAlbumId)).thenReturn(albumUsedMusicResponse);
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
		when(aladinAlbumClient.fetchAlbumDetail(aladinAlbumId))
				.thenReturn(new AladinMusicReleaseResponse(List.of(new AladinMusicReleaseItem(
						"Team Baby LP",
						"https://example.com/new-release",
						"검정치마",
						"2026-05-13",
						"신보 설명",
						null,
						"9790000000001",
						aladinAlbumId,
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
						null))));

		mockMvc.perform(get("/api/v1/artists").param("q", "검정치마").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].artistId").value(artist.getId()))
				.andExpect(jsonPath("$.items[0].name").value("검정치마"))
				.andExpect(jsonPath("$.items[0].initial").value("G"));

		mockMvc.perform(get("/api/v1/artists").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.limit").value(20))
				.andExpect(jsonPath("$.offset").value(0))
				.andExpect(jsonPath("$.items[0].name").value("000 Default Artist"));

		mockMvc.perform(get("/api/v1/artists").param("q", " ").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].name").value("000 Default Artist"));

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

		mockMvc.perform(get("/api/v1/aladin/{albumId}", aladinAlbumId).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.aladinItemId").value(aladinAlbumId))
				.andExpect(jsonPath("$.data.title").value("Team Baby LP"))
				.andExpect(jsonPath("$.data.used.usedPrice").value(39000))
				.andExpect(jsonPath("$.data.used.usedType").value("userUsed"))
				.andExpect(jsonPath("$.data.reviewSummary.ratingCount").value(1));

		mockMvc.perform(get("/api/v1/collections/summary").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.counts.total").value(1));

		mockMvc.perform(get("/api/v1/collections/{collectionItemId}", item.getId()).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.collectionItemId").value(item.getId()))
				.andExpect(jsonPath("$.data.album.aladinItemId").value(111222333L));

		mockMvc.perform(get("/api/v1/albums/{albumId}/reviews", aladinAlbumId).with(jwtFor(user)))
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
				.andExpect(jsonPath("$.data.items[0].album.albumId").value(aladinAlbumId));

		mockMvc.perform(get("/api/v1/aladin/new-releases").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("New releases retrieved"))
				.andExpect(jsonPath("$.data.items[0].newReleaseId").value(newRelease.getId()))
				.andExpect(jsonPath("$.data.items[0].aladinItemId").value(111222333L))
				.andExpect(jsonPath("$.data.items[0].title").value("Team Baby LP"))
				.andExpect(jsonPath("$.data.items[0].mediaType").value("LP"));

		mockMvc.perform(get("/api/v1/aladin/used").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].aladinItemId").value(393132321L))
				.andExpect(jsonPath("$.data.items[0].usedPrice").value(39000));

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
		long aladinAlbumId = 222111000L;
		ReviewEntity review = reviewRepository.save(ReviewEntity.create(
				user,
				aladinAlbumId,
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

		mockMvc.perform(get("/api/v1/albums/{albumId}/reviews", aladinAlbumId).with(jwtFor(user)))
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

		mockMvc.perform(get("/api/v1/albums/{albumId}/reviews", aladinAlbumId).with(jwtFor(user)))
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
	void deletesWishlistItemByAladinAlbumIdIdempotently() throws Exception {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"wishlist-delete-user",
				"wishlist-delete@example.com",
				"위시리스트사용자",
				null));
		collectionItemRepository.save(CollectionItemEntity.create(
				user,
				555666777L,
				"Wish Album LP",
				"Wish Artist",
				"2026-06-01",
				MediaType.LP,
				"음반>가요>LP",
				"https://example.com/wish.jpg",
				55000,
				39000,
				com.discpedia.dto.v1.ApiEnums.CollectionStatus.WISHLIST,
				com.discpedia.dto.v1.ApiEnums.AlbumCondition.NEW,
				0,
				null,
				null,
				null));
		collectionItemRepository.save(CollectionItemEntity.create(
				user,
				555666777L,
				"Wish Album LP",
				"Wish Artist",
				"2026-06-01",
				MediaType.LP,
				"음반>가요>LP",
				"https://example.com/owned.jpg",
				55000,
				39000,
				com.discpedia.dto.v1.ApiEnums.CollectionStatus.OWNED,
				com.discpedia.dto.v1.ApiEnums.AlbumCondition.SEALED,
				39000,
				LocalDate.of(2026, 6, 2),
				"알라딘",
				null));

		mockMvc.perform(delete("/api/v1/albums/{albumId}/wishlist", 555666777L).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Album wishlist deleted"));

		mockMvc.perform(get("/api/v1/collections/summary").with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.counts.total").value(1))
				.andExpect(jsonPath("$.data.counts.wishlist").value(0));

		mockMvc.perform(delete("/api/v1/albums/{albumId}/wishlist", 555666777L).with(jwtFor(user)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Album wishlist deleted"));
	}

	@Test
	void createsReviewForAladinAlbumAndRejectsDuplicateOrMissingAlbum() throws Exception {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"review-create-user",
				"review-create@example.com",
				"리뷰사용자",
				null));
		when(aladinAlbumClient.fetchAlbumDetail(333444555L))
				.thenReturn(new AladinMusicReleaseResponse(List.of(new AladinMusicReleaseItem(
						"OK Computer CD",
						"https://example.com/ok-computer",
						"Radiohead",
						"1997-05-28",
						"상품 설명",
						null,
						"9790000000003",
						333444555L,
						19000,
						22000,
						"MUSIC",
						"",
						0,
						"https://example.com/ok-computer.jpg",
						1,
						"음반>록>CD",
						"알라딘(디폴트)",
						31,
						false,
						true,
						0,
						null,
						null,
						null))));
		when(aladinAlbumClient.fetchAlbumDetail(999888777L))
				.thenReturn(new AladinMusicReleaseResponse(List.of()));

		mockMvc.perform(post("/api/v1/albums/{albumId}/reviews", 333444555L)
						.with(jwtFor(user))
						.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
						.content("""
								{
								  "rating": 4.5,
								  "content": "처음 입문하기 좋은 앨범"
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.albumId").value(333444555L));

		mockMvc.perform(post("/api/v1/albums/{albumId}/reviews", 333444555L)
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

		mockMvc.perform(post("/api/v1/albums/{albumId}/reviews", 999888777L)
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

	@Test
	void aladinListEndpointsReturnBadRequestForInvalidEnumFilters() throws Exception {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"invalid-filter-user",
				"invalid-filter-user@example.com",
				"필터오류사용자",
				null));

		mockMvc.perform(get("/api/v1/aladin/new-releases")
						.param("mediaType", "바이닐")
						.param("genre", "클래식")
						.with(jwtFor(user)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));

		mockMvc.perform(get("/api/v1/aladin/used")
						.param("genre", "클래식")
						.with(jwtFor(user)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}

	private static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor jwtFor(UserEntity user) {
		return jwt().jwt(jwt -> jwt.subject(user.getId().toString()));
	}
}
