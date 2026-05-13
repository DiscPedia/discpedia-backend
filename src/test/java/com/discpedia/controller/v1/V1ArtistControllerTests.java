package com.discpedia.controller.v1;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.config.JwtProperties;
import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.dto.spotify.SpotifyArtistDetailResponse;
import com.discpedia.dto.spotify.SpotifyArtistSearchResponse;
import com.discpedia.dto.spotify.SpotifyImageResponse;
import com.discpedia.service.spotify.SpotifyArtistService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(V1ArtistController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({JwtProperties.class, RefreshTokenCookieFactory.class})
class V1ArtistControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private SpotifyArtistService artistService;

	@Test
	void searchArtistsReturnsSpotifyArtists() throws Exception {
		when(artistService.searchArtists("iu", null, 20, 0))
				.thenReturn(new SpotifyArtistSearchResponse(
						20,
						0,
						1,
						null,
						null,
						List.of(new SpotifyArtistDetailResponse(
								"artist-1",
								"IU",
								"https://open.spotify.com/artist/artist-1",
								"https://api.spotify.com/v1/artists/artist-1",
								"spotify:artist:artist-1",
								List.of(new SpotifyImageResponse("https://i.scdn.co/image/artist", 640, 640)),
								List.of("k-pop"),
								85,
								1234567))));

		mockMvc.perform(get("/api/v1/artists").param("q", "iu"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.limit").value(20))
				.andExpect(jsonPath("$.offset").value(0))
				.andExpect(jsonPath("$.total").value(1))
				.andExpect(jsonPath("$.items[0].id").value("artist-1"))
				.andExpect(jsonPath("$.items[0].name").value("IU"))
				.andExpect(jsonPath("$.items[0].spotifyUrl").value("https://open.spotify.com/artist/artist-1"))
				.andExpect(jsonPath("$.items[0].href").value("https://api.spotify.com/v1/artists/artist-1"))
				.andExpect(jsonPath("$.items[0].uri").value("spotify:artist:artist-1"))
				.andExpect(jsonPath("$.items[0].images[0].url").value("https://i.scdn.co/image/artist"))
				.andExpect(jsonPath("$.items[0].genres[0]").value("k-pop"))
				.andExpect(jsonPath("$.items[0].popularity").value(85))
				.andExpect(jsonPath("$.items[0].followersTotal").value(1234567));
	}

	@Test
	void searchArtistsRejectsMissingQuery() throws Exception {
		mockMvc.perform(get("/api/v1/artists"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}

	@Test
	void searchArtistsRejectsBlankQuery() throws Exception {
		mockMvc.perform(get("/api/v1/artists").param("q", " "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}

	@Test
	void searchArtistsRejectsInvalidLimitOffsetAndMarket() throws Exception {
		mockMvc.perform(get("/api/v1/artists")
						.param("q", "iu")
						.param("market", "korea")
						.param("limit", "51")
						.param("offset", "1001"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}
}
