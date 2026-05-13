package com.discpedia.controller.v1;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.config.JwtProperties;
import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.dto.spotify.SpotifyAlbumResponse;
import com.discpedia.dto.spotify.SpotifyAlbumSearchResponse;
import com.discpedia.service.spotify.SpotifyAlbumService;
import com.discpedia.service.v1.V1AlbumService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
}
