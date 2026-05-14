package com.discpedia.controller.v1;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.config.JwtProperties;
import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.dto.v1.V1ArtistDtos.ArtistSearchResponse;
import com.discpedia.dto.v1.V1ArtistDtos.FavoriteArtistResponse;
import com.discpedia.service.v1.V1ArtistService;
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
	private V1ArtistService artistService;

	@Test
	void searchArtistsReturnsInternalArtists() throws Exception {
		when(artistService.searchArtists("iu", 20, 0))
				.thenReturn(new ArtistSearchResponse(
						20,
						0,
						1,
						List.of(new FavoriteArtistResponse(1L, "IU", "I"))));

		mockMvc.perform(get("/api/v1/artists").param("q", "iu"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.limit").value(20))
				.andExpect(jsonPath("$.offset").value(0))
				.andExpect(jsonPath("$.total").value(1))
				.andExpect(jsonPath("$.items[0].artistId").value(1L))
				.andExpect(jsonPath("$.items[0].name").value("IU"))
				.andExpect(jsonPath("$.items[0].initial").value("I"));
	}

	@Test
	void searchArtistsReturnsDefaultListWhenQueryIsMissing() throws Exception {
		when(artistService.searchArtists(null, 20, 0))
				.thenReturn(new ArtistSearchResponse(
						20,
						0,
						1,
						List.of(new FavoriteArtistResponse(1L, "Adele", "A"))));

		mockMvc.perform(get("/api/v1/artists"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.limit").value(20))
				.andExpect(jsonPath("$.offset").value(0))
				.andExpect(jsonPath("$.total").value(1))
				.andExpect(jsonPath("$.items[0].name").value("Adele"));
	}

	@Test
	void searchArtistsReturnsDefaultListWhenQueryIsBlank() throws Exception {
		when(artistService.searchArtists(" ", 20, 0))
				.thenReturn(new ArtistSearchResponse(
						20,
						0,
						1,
						List.of(new FavoriteArtistResponse(1L, "Adele", "A"))));

		mockMvc.perform(get("/api/v1/artists").param("q", " "))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.limit").value(20))
				.andExpect(jsonPath("$.items[0].name").value("Adele"));
	}

	@Test
	void searchArtistsRejectsInvalidLimitAndOffset() throws Exception {
		mockMvc.perform(get("/api/v1/artists")
						.param("q", "iu")
						.param("limit", "51")
						.param("offset", "1001"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("BAD_REQUEST"));
	}
}
