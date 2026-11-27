package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.JsonNode;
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

	@Test
	void concurrentRefreshesPublishOnlyOneResultForTheSameVersion() throws Exception {
		var auth = user("recommendation-concurrent");
		generateRecommendations();
		var bothGenerating = new CountDownLatch(2);
		when(model.generate(anyString(), any())).thenAnswer(invocation -> {
			bothGenerating.countDown();
			assertThat(bothGenerating.await(5, TimeUnit.SECONDS)).isTrue();
			return modelOutput();
		});

		var executor = Executors.newFixedThreadPool(2);
		try {
			var first = executor.submit(() -> mvc.perform(post(BASE + "/refresh").with(auth))
					.andReturn().getResponse().getStatus());
			var second = executor.submit(() -> mvc.perform(post(BASE + "/refresh").with(auth))
					.andReturn().getResponse().getStatus());
			assertThat(List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
					.containsExactlyInAnyOrder(200, 409);
		}
		finally {
			executor.shutdownNow();
		}
		mvc.perform(get(BASE + "/current").with(auth)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items.length()").value(4));
	}

	@Test
	void chatInheritsBudgetAndRecommendsVerifiedCd() throws Exception {
		var auth = user("recommendation-chat-cd");
		when(model.generate(anyString(), any())).thenReturn(mapper.readTree("""
				{"criteriaChanges":{"mediaType":"CD"},"cheaper":false,"candidates":[
				  {"title":"First","artist":"Artist","reason":"차분한 기타 연주"},
				  {"title":"Second","artist":"Artist","reason":"밤에 듣기 좋은 음반"}
				]}
				"""));
		searchedAlbum(301, "First", MediaType.CD, 49000);
		searchedAlbum(302, "Second", MediaType.CD, 51000);

		mvc.perform(post("/api/v1/ai/chat").with(auth).contentType("application/json").content("""
						{"text":"CD로도 보여줘","previousCriteria":{"mediaType":"LP","maxPrice":50000}}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.criteria.mediaType").value("CD"))
				.andExpect(jsonPath("$.data.criteria.maxPrice").value(50000))
				.andExpect(jsonPath("$.data.items.length()").value(1))
				.andExpect(jsonPath("$.data.items[0].albumId").value(301));
	}

	@Test
	void chatAsksForBudgetWhenCheaperHasNoBaseline() throws Exception {
		var auth = user("recommendation-chat-budget");
		when(model.generate(anyString(), any())).thenReturn(mapper.readTree("""
				{"criteriaChanges":{"usedOnly":true},"cheaper":true,"candidates":[]}
				"""));

		mvc.perform(post("/api/v1/ai/chat").with(auth).contentType("application/json").content("""
						{"text":"중고로 더 싸게"}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.reply").value("얼마 이하의 음반을 찾으세요?"))
				.andExpect(jsonPath("$.data.criteria.usedOnly").value(true))
				.andExpect(jsonPath("$.data.items").isEmpty());
		verifyNoInteractions(catalog);
	}

	@Test
	void chatRejectsInvalidInputsWithoutCallingModel() throws Exception {
		var auth = user("recommendation-chat-invalid");
		mvc.perform(post("/api/v1/ai/chat")).andExpect(status().isUnauthorized());
		mvc.perform(post("/api/v1/ai/chat").with(auth).contentType("application/json").content("""
						{"text":"음반 추천","previousCriteria":{"maxPrice":-10}}
						"""))
				.andExpect(status().isBadRequest());
		verifyNoInteractions(model, catalog);
	}

	private void generateRecommendations() {
		when(model.generate(anyString(), any())).thenReturn(modelOutput());
		searchedAlbum(101, "First");
		searchedAlbum(102, "Second");
		searchedAlbum(103, "Third");
		searchedAlbum(104, "Fourth");
	}

	private JsonNode modelOutput() {
		return mapper.readTree("""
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
				""");
	}

	private void searchedAlbum(long id, String title) {
		searchedAlbum(id, title, MediaType.LP, 41000);
	}

	private void searchedAlbum(long id, String title, MediaType mediaType, int price) {
		var album = new CatalogAlbum(id, title, "Artist", mediaType, null, null, null, null, null,
				"가요>인디", price, price, null, null, null, "MUSIC", "판매중", 0, 0, false, null, 0, null);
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
