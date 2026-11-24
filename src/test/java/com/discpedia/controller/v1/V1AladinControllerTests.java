package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.config.JwtProperties;
import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumSearchResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumDetailResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumUsedInfoResponse;
import com.discpedia.dto.v1.V1AlbumDtos.ReviewSummaryResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumResponse;
import com.discpedia.dto.v1.V1NewReleaseDtos.NewReleaseResponse;
import com.discpedia.service.v1.V1AlbumService;
import com.discpedia.service.v1.V1MarketService;
import com.discpedia.service.v1.V1NewReleaseService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.oauth2.jwt.Jwt;

@WebMvcTest(V1AladinController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({JwtProperties.class, RefreshTokenCookieFactory.class})
class V1AladinControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private V1AlbumService v1AlbumService;

	@MockitoBean
	private V1NewReleaseService v1NewReleaseService;

	@MockitoBean
	private V1MarketService v1MarketService;

	@Test
	void searchAlbumsReturnsAladinAlbums() throws Exception {
		when(v1AlbumService.searchAlbums("team baby", "검정치마", 5, 0))
				.thenReturn(new AlbumSearchResponse(
						5,
						0,
						1,
						List.of(new AlbumResponse(
								111222333L,
								"Team Baby LP",
								"검정치마",
								MediaType.LP,
								"2026-05-13",
								"https://example.com/team-baby.jpg",
								"https://example.com/product",
								"알라딘(디폴트)",
								"음반>가요>LP",
								39000,
								55000))));

		mockMvc.perform(get("/api/v1/aladin").param("q", "team baby").param("artist", "검정치마"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.limit").value(5))
				.andExpect(jsonPath("$.offset").value(0))
				.andExpect(jsonPath("$.total").value(1))
				.andExpect(jsonPath("$.items[0].aladinItemId").value(111222333L))
				.andExpect(jsonPath("$.items[0].title").value("Team Baby LP"))
				.andExpect(jsonPath("$.items[0].artistName").value("검정치마"))
				.andExpect(jsonPath("$.items[0].productUrl").value("https://example.com/product"));
	}

	@Test
	void searchAlbumsRejectsMissingQuery() throws Exception {
		mockMvc.perform(get("/api/v1/aladin"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}

	@Test
	void searchAlbumsRejectsBlankQuery() throws Exception {
		mockMvc.perform(get("/api/v1/aladin").param("q", " "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}

	@Test
	void searchAlbumsRejectsInvalidLimitAndOffset() throws Exception {
		mockMvc.perform(get("/api/v1/aladin")
						.param("q", "radiohead")
						.param("limit", "51")
						.param("offset", "200"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}

	@Test
	void albumDetailReturnsAladinAlbumWithReviewSummary() {
		when(v1AlbumService.album(1L, 111222333L))
				.thenReturn(new AlbumDetailResponse(
						111222333L,
						"Team Baby LP",
						"검정치마",
						MediaType.LP,
						"2026-05-13",
						"https://example.com/team-baby.jpg",
						"https://example.com/product",
						"알라딘(디폴트)",
						"음반>가요>LP",
						39000,
						55000,
						"상품 설명",
						null,
						"9790000000001",
						"MUSIC",
						"",
						0,
						31,
						false,
						true,
						0,
						null,
						new AlbumUsedInfoResponse(39000, 55000, "userUsed", null, null, null),
						new ReviewSummaryResponse(4.5, 2, Map.of("5", 1, "4", 1, "3", 0, "2", 0, "1", 0))));
		V1AladinController controller = new V1AladinController(v1AlbumService, v1NewReleaseService, v1MarketService);

		var response = controller.album(jwt(), 111222333L);

		assertThat(response.success()).isTrue();
		assertThat(response.data().aladinItemId()).isEqualTo(111222333L);
		assertThat(response.data().title()).isEqualTo("Team Baby LP");
		assertThat(response.data().used().usedPrice()).isEqualTo(39000);
		assertThat(response.data().reviewSummary().averageRating()).isEqualTo(4.5);
		verify(v1AlbumService).album(1L, 111222333L);
	}

	@Test
	void newReleasesReturnsStoredAladinReleases() throws Exception {
		when(v1NewReleaseService.newReleases(null, null, 0, 20))
				.thenReturn(new PageResponse<>(
						List.of(new NewReleaseResponse(
								1L,
								111222333L,
								"Team Baby LP",
								"검정치마",
								MediaType.LP,
								"2026-05-13",
								39000,
								55000,
								"https://example.com/team-baby.jpg",
								"https://example.com/product",
								"음반>가요>LP",
								"알라딘(디폴트)")),
						0,
						20,
						1,
						1,
						false));

		mockMvc.perform(get("/api/v1/aladin/new-releases"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("New releases retrieved"))
				.andExpect(jsonPath("$.data.items[0].aladinItemId").value(111222333L));
	}

	@Test
	void newReleasesPassesMediaTypeAndGenreFilters() throws Exception {
		when(v1NewReleaseService.newReleases(MediaType.LP, MusicGenre.INDIE_ROCK, 0, 20))
				.thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, false));

		mockMvc.perform(get("/api/v1/aladin/new-releases")
						.param("mediaType", "LP")
						.param("genre", "INDIE_ROCK"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("New releases retrieved"));

		verify(v1NewReleaseService).newReleases(MediaType.LP, MusicGenre.INDIE_ROCK, 0, 20);
	}

	@Test
	void newReleasesRejectsInvalidEnumFiltersAsBadRequest() throws Exception {
		mockMvc.perform(get("/api/v1/aladin/new-releases")
						.param("mediaType", "바이닐")
						.param("genre", "클래식"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}

	@Test
	void usedAlbumsReturnsLatestUsedAladinAlbums() throws Exception {
		when(v1MarketService.marketAlbums(null, null, 0, 20))
				.thenReturn(new PageResponse<>(
						List.of(new MarketAlbumResponse(
								393132321L,
								"Team Baby LP",
								"검정치마",
								MediaType.LP,
								39000,
								55000,
								"https://example.com/team-baby.jpg",
								"https://example.com/product",
								"userUsed",
								"중고샵>음반>LP>가요",
								"알라딘(디폴트)")),
						0,
						20,
						1,
						1,
						false));

		mockMvc.perform(get("/api/v1/aladin/used"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Market albums retrieved"))
				.andExpect(jsonPath("$.data.items[0].aladinItemId").value(393132321L))
				.andExpect(jsonPath("$.data.items[0].usedPrice").value(39000));
	}

	@Test
	void usedAlbumsPassesMediaTypeAndGenreFilters() throws Exception {
		when(v1MarketService.marketAlbums(MediaType.CD, MusicGenre.CLASSIC, 0, 20))
				.thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, false));

		mockMvc.perform(get("/api/v1/aladin/used")
						.param("mediaType", "CD")
						.param("genre", "CLASSIC"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Market albums retrieved"));

		verify(v1MarketService).marketAlbums(MediaType.CD, MusicGenre.CLASSIC, 0, 20);
	}

	@Test
	void usedAlbumsRejectsInvalidEnumFiltersAsBadRequest() throws Exception {
		mockMvc.perform(get("/api/v1/aladin/used").param("genre", "클래식"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}

	private static Jwt jwt() {
		return Jwt.withTokenValue("token")
				.header("alg", "none")
				.subject("1")
				.build();
	}
}
