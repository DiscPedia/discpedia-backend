package com.discpedia.controller.v1;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.ai.AiModelClient;
import com.discpedia.service.catalog.CatalogAlbum;
import com.discpedia.service.catalog.CatalogClient;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:ai_recommendation;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class V1AiRecommendationIntegrationTests {

	private static final String BASE = "/api/v1/ai/recommendations";
	private static final Instant NOW = Instant.parse("2026-11-23T01:00:00Z");

	@Autowired
	private MockMvc mvc;
	@Autowired
	private UserRepository users;
	@Autowired
	private ObjectMapper mapper;
	@MockitoBean
	private AiModelClient model;
	@MockitoBean
	private CatalogClient catalog;
	@MockitoBean
	private Clock clock;

	@BeforeEach
	void fixedTime() {
		when(clock.instant()).thenReturn(NOW);
	}

	@Test
	void currentIsAuthenticatedReadOnlyAndStartsEmpty() throws Exception {
		var auth = user("empty");
		mvc.perform(get(BASE + "/current")).andExpect(status().isUnauthorized());
		mvc.perform(get(BASE + "/current").with(auth))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("NOT_GENERATED"));
		verifyNoInteractions(model, catalog);
	}

	@Test
	void savesRankedResultsAndAppliesOwnerScopedIdempotentFeedback() throws Exception {
		var owner = user("recommendation-owner");
		var other = user("recommendation-other");
		generateRecommendations();

		mvc.perform(post(BASE + "/refresh").with(owner))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.items.length()").value(4));
		mvc.perform(get(BASE + "/current").param("limit", "3").with(owner))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.items.length()").value(3))
				.andExpect(jsonPath("$.data.items[0].albumId").value(101))
				.andExpect(jsonPath("$.data.items[1].albumId").value(102))
				.andExpect(jsonPath("$.data.items[2].albumId").value(103));
		dismiss(101, other, 404);
		dismiss(102, owner, 200);
		dismiss(102, owner, 200);

		mvc.perform(post(BASE + "/refresh").with(owner))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.items.length()").value(3))
				.andExpect(jsonPath("$.data.items[0].albumId").value(101))
				.andExpect(jsonPath("$.data.items[1].albumId").value(103))
				.andExpect(jsonPath("$.data.items[2].albumId").value(104));
		mvc.perform(get(BASE + "/current").with(other))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.items").isEmpty());
	}

	@Test
	void rejectsInvalidFeedbackAndLimit() throws Exception {
		var auth = user("recommendation-invalid");
		mvc.perform(put(BASE + "/feedback/101").with(auth).contentType("application/json")
						.content("{\"action\":\"UNSUPPORTED\"}"))
				.andExpect(status().isBadRequest());
		mvc.perform(get(BASE + "/current").param("limit", "6").with(auth))
				.andExpect(status().isBadRequest());
	}

	@Test
	void preservesPriorWeekAfterUpstreamFailure() throws Exception {
		var owner = user("recommendation-stale");
		generateRecommendations();
		mvc.perform(post(BASE + "/refresh").with(owner)).andExpect(status().isOk());

		when(clock.instant()).thenReturn(NOW.plusSeconds(7 * 24 * 3600));
		when(model.generate(anyString(), any()))
				.thenThrow(new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_MODEL_UNAVAILABLE", "Unavailable"));

		mvc.perform(post(BASE + "/refresh").with(owner)).andExpect(status().isServiceUnavailable());
		mvc.perform(get(BASE + "/current").with(owner)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.stale").value(true))
				.andExpect(jsonPath("$.data.weekStart").value("2026-11-23"))
				.andExpect(jsonPath("$.data.items.length()").value(4));
	}

	private void generateRecommendations() {
		when(model.generate(anyString(), any())).thenReturn(mapper.readTree("""
				{
				  "tasteSummary":"인디 록을 추천해요",
				  "tasteTags":["#인디록"],
				  "candidates":[
				    {"title":"First","artist":"Artist","reason":"첫 번째 추천"},
				    {"title":"Second","artist":"Artist","reason":"두 번째 추천"},
				    {"title":"Third","artist":"Artist","reason":"세 번째 추천"},
				    {"title":"Fourth","artist":"Artist","reason":"네 번째 추천"}
				  ]
				}
				"""));
		searchedAlbum(101, "First");
		searchedAlbum(102, "Second");
		searchedAlbum(103, "Third");
		searchedAlbum(104, "Fourth");
	}

	private void searchedAlbum(long id, String title) {
		var album = new CatalogAlbum(id, title, "Artist", MediaType.LP, null, null, null, null, null,
				"가요>인디", 41000, 45000, null, null, null, "MUSIC", "판매중", 0, 0, false, null, 0, null);
		when(catalog.search(eq(title + " Artist"), anyInt(), eq(0)))
				.thenReturn(new CatalogClient.AlbumPage(List.of(album), 1));
	}

	private RequestPostProcessor user(String providerId) {
		var user = users.save(UserEntity.oauth("google", providerId, null, providerId, null));
		return jwt().jwt(token -> token.subject(user.getId().toString()));
	}

	private void dismiss(long albumId, RequestPostProcessor auth, int expectedStatus) throws Exception {
		mvc.perform(put(BASE + "/feedback/{albumId}", albumId).with(auth).contentType("application/json")
						.content("""
								{"action":"DISMISSED"}
								"""))
				.andExpect(status().is(expectedStatus));
	}
}
