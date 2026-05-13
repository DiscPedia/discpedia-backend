package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.config.JwtProperties;
import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.dto.spotify.SpotifyAlbumResponse;
import com.discpedia.dto.spotify.SpotifyAlbumSearchResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumDetailResponse;
import com.discpedia.dto.v1.V1AlbumDtos.ReviewSummaryResponse;
import com.discpedia.service.spotify.SpotifyAlbumService;
import com.discpedia.service.v1.V1AlbumService;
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

@WebMvcTest(V1AlbumController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({JwtProperties.class, RefreshTokenCookieFactory.class})
class V1AlbumControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private SpotifyAlbumService albumService;

	@MockitoBean
	private V1AlbumService v1AlbumService;

	@Test
	void searchAlbumsReturnsSpotifyAlbums() throws Exception {
		when(albumService.searchAlbums("radiohead", null, 5, 0))
				.thenReturn(new SpotifyAlbumSearchResponse(
						5,
						0,
						1,
						null,
						null,
						List.of(new SpotifyAlbumResponse(
								"album-1",
								"OK Computer",
								"album",
								12,
								"1997-05-28",
								"day",
								"https://open.spotify.com/album/album-1",
								"spotify:album:album-1",
								List.of(),
								List.of()))));

		mockMvc.perform(get("/api/v1/albums").param("q", "radiohead"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.limit").value(5))
				.andExpect(jsonPath("$.offset").value(0))
				.andExpect(jsonPath("$.total").value(1))
				.andExpect(jsonPath("$.items[0].id").value("album-1"))
				.andExpect(jsonPath("$.items[0].name").value("OK Computer"))
				.andExpect(jsonPath("$.items[0].spotifyUrl").value("https://open.spotify.com/album/album-1"));
	}

	@Test
	void searchAlbumsRejectsMissingQuery() throws Exception {
		mockMvc.perform(get("/api/v1/albums"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}

	@Test
	void searchAlbumsRejectsBlankQuery() throws Exception {
		mockMvc.perform(get("/api/v1/albums").param("q", " "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}

	@Test
	void searchAlbumsRejectsInvalidLimitOffsetAndMarket() throws Exception {
		mockMvc.perform(get("/api/v1/albums")
						.param("q", "radiohead")
						.param("market", "korea")
						.param("limit", "11")
						.param("offset", "1001"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}

	@Test
	void albumDetailReturnsSpotifyAlbumWithReviewSummary() throws Exception {
		when(v1AlbumService.album(1L, "album-1"))
				.thenReturn(new AlbumDetailResponse(
						"album-1",
						"OK Computer",
						"album",
						12,
						"1997-05-28",
						"day",
						"https://open.spotify.com/album/album-1",
						"spotify:album:album-1",
						List.of(),
						List.of(),
						new ReviewSummaryResponse(4.5, 2, Map.of("5", 1, "4", 1, "3", 0, "2", 0, "1", 0))));
		V1AlbumController controller = new V1AlbumController(albumService, v1AlbumService);

		var response = controller.album(jwt(), "album-1");

		assertThat(response.success()).isTrue();
		assertThat(response.data().albumId()).isEqualTo("album-1");
		assertThat(response.data().name()).isEqualTo("OK Computer");
		assertThat(response.data().reviewSummary().averageRating()).isEqualTo(4.5);
		verify(v1AlbumService).album(1L, "album-1");
	}

	private static Jwt jwt() {
		return Jwt.withTokenValue("token")
				.header("alg", "none")
				.subject("1")
				.build();
	}
}
