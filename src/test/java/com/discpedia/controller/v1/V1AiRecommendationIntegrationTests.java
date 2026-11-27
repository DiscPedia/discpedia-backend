package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.ai.AiModelClient;
import com.discpedia.service.catalog.CatalogAlbum;
import com.discpedia.service.catalog.CatalogClient;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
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
import org.springframework.test.web.servlet.ResultActions;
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
	@Autowired
	private MarketPriceSnapshotRepository marketPrices;
	@Autowired
	private CollectionItemRepository collections;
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

	@Test
	void savesRoomTurnsAndRecallsARecommendationAfterCompaction() throws Exception {
		var auth = user("ai-room-owner");
		var outsider = user("ai-room-outsider");
		String roomId = createRoom(auth);
		mvc.perform(get("/api/v1/ai/conversations")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/v1/ai/conversations").with(auth)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].conversationId").value(roomId));
		mvc.perform(get("/api/v1/ai/conversations").with(outsider)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items").isEmpty());
		var original = mapper.readTree("""
				{"criteriaChanges":{"mediaType":"CD","maxPrice":50000},"cheaper":false,"candidates":[
				  {"title":"First","artist":"Artist","reason":"첫 추천 음반"}
				]}
				""");
		var empty = mapper.readTree("""
				{"criteriaChanges":{},"cheaper":false,"candidates":[]}
				""");
		when(model.generate(anyString(), any())).thenAnswer(invocation -> {
			String instructions = invocation.getArgument(0);
			JsonNode input = mapper.valueToTree(invocation.getArgument(1));
			if (instructions.contains("Compact older turns")) {
				assertThat(input.path("turns").get(0).path("turnNumber").asInt()).isEqualTo(1);
				return mapper.readTree("""
						{"summary":"첫 대화에서 인디 CD를 추천했고 1번 대화의 첫 카드가 First였다."}
						""");
			}
			return switch (input.path("text").asText()) {
				case "첫 추천" -> original;
				case "1번 대화 첫 음반 다시 보여줘" -> {
					var context = input.path("conversation");
					assertThat(context.path("summary").asText()).contains("First");
					assertThat(context.path("recentTurns").get(0).path("turnNumber").asInt()).isEqualTo(6);
					assertThat(input.path("previousCriteria").path("maxPrice").asInt()).isEqualTo(50000);
					yield mapper.readTree("""
							{"historyReference":{"turnNumber":1,"cardPosition":1,"operation":"RECALL"}}
							""");
				}
				case "1번 대화 첫 음반 중고가" -> mapper.readTree("""
						{"historyReference":{"turnNumber":1,"cardPosition":1,"operation":"USED_PRICE"}}
						""");
				case "전에 추천한 First CD 다시 보여줘" -> {
					var context = input.path("conversation");
					assertThat(context.path("summary").asText()).contains("First");
					assertThat(context.path("recentTurns").get(0).path("turnNumber").asInt()).isEqualTo(6);
					yield mapper.readTree("""
							{"historyReference":{"operation":"RECALL","query":"First","mediaType":"CD"}}
							""");
				}
				default -> empty;
			};
		});
		searchedAlbum(601, "First", MediaType.CD, 16000);

		sendRoomMessage(roomId, auth, "첫 추천", UUID.randomUUID()).andExpect(status().isCreated());
		for (int turn = 2; turn <= 11; turn++) {
			sendRoomMessage(roomId, auth, "후속 " + turn, UUID.randomUUID()).andExpect(status().isCreated());
		}
		sendRoomMessage(roomId, auth, "전에 추천한 First CD 다시 보여줘", UUID.randomUUID())
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.turnNumber").value(12))
				.andExpect(jsonPath("$.data.response.items[0].albumId").value(601));
		sendRoomMessage(roomId, auth, "1번 대화 첫 음반 다시 보여줘", UUID.randomUUID())
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.turnNumber").value(13))
				.andExpect(jsonPath("$.data.response.items[0].albumId").value(601));

		marketPrices.save(MarketPriceSnapshotEntity.create(601L, LocalDate.of(2026, 11, 23), 12000, 1, NOW));
		sendRoomMessage(roomId, auth, "1번 대화 첫 음반 중고가", UUID.randomUUID())
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.response.items[0].usedPrice").value(12000));

		mvc.perform(get("/api/v1/ai/conversations/{id}/messages", roomId).with(auth))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.totalItems").value(14))
				.andExpect(jsonPath("$.data.items[13].text").value("첫 추천"));
		mvc.perform(get("/api/v1/ai/conversations/{id}/messages", roomId).with(outsider))
				.andExpect(status().isNotFound());
		sendRoomMessage(roomId, outsider, "남의 채팅 접근", UUID.randomUUID()).andExpect(status().isNotFound());
	}

	@Test
	void replaysTheSameClientMessageAndRejectsDifferentContentWithTheSameId() throws Exception {
		var auth = user("ai-room-retry");
		String roomId = createRoom(auth);
		var clientId = UUID.randomUUID();
		when(model.generate(anyString(), any())).thenReturn(mapper.readTree("""
				{"criteriaChanges":{},"cheaper":false,"candidates":[]}
				"""));

		sendRoomMessage(roomId, auth, "첫 질문", clientId).andExpect(status().isCreated());
		sendRoomMessage(roomId, auth, "첫 질문", clientId).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.turnNumber").value(1));
		sendRoomMessage(roomId, auth, "다른 질문", clientId).andExpect(status().isConflict());
		verify(model).generate(anyString(), any());
	}

	@Test
	void preservesCommittedMessagesWhenCompactionFails() throws Exception {
		var auth = user("ai-room-compaction-failure");
		String roomId = createRoom(auth);
		var empty = mapper.readTree("""
				{"criteriaChanges":{},"cheaper":false,"candidates":[]}
				""");
		when(model.generate(anyString(), any())).thenAnswer(invocation -> {
			String instructions = invocation.getArgument(0);
			if (instructions.contains("Compact older turns")) {
				throw new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_MODEL_UNAVAILABLE", "Unavailable");
			}
			return empty;
		});
		for (int turn = 1; turn <= 11; turn++) {
			sendRoomMessage(roomId, auth, "질문 " + turn, UUID.randomUUID()).andExpect(status().isCreated());
		}
		sendRoomMessage(roomId, auth, "압축 시도", UUID.randomUUID()).andExpect(status().isServiceUnavailable());
		mvc.perform(get("/api/v1/ai/conversations/{id}/messages", roomId).with(auth))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.totalItems").value(11))
				.andExpect(jsonPath("$.data.items[10].text").value("질문 1"));
	}

	@Test
	void comparesPreviousCdsByObservedUsedPrice() throws Exception {
		var auth = user("ai-room-compare-used");
		String roomId = createRoom(auth);
		var original = mapper.readTree("""
				{"criteriaChanges":{},"cheaper":false,"candidates":[
				  {"title":"First","artist":"Artist","reason":"첫 번째"},
				  {"title":"Second","artist":"Artist","reason":"두 번째"},
				  {"title":"Third","artist":"Artist","reason":"세 번째"}
				]}
				""");
		var compare = mapper.readTree("""
				{"historyReference":{"operation":"COMPARE_USED","mediaType":"CD"}}
				""");
		when(model.generate(anyString(), any())).thenReturn(original, compare);
		searchedAlbum(701, "First", MediaType.CD, 18000);
		searchedAlbum(702, "Second", MediaType.CD, 24000);
		searchedAlbum(703, "Third", MediaType.LP, 30000);
		var today = LocalDate.of(2026, 11, 23);
		marketPrices.save(MarketPriceSnapshotEntity.create(701L, today, 12000, 1, NOW));
		marketPrices.save(MarketPriceSnapshotEntity.create(702L, today, 8000, 1, NOW));
		marketPrices.save(MarketPriceSnapshotEntity.create(703L, today, 4000, 1, NOW));

		sendRoomMessage(roomId, auth, "음반 추천", UUID.randomUUID()).andExpect(status().isCreated());
		sendRoomMessage(roomId, auth, "아까 추천한 CD 중 중고로 가장 싼 건 뭐야?", UUID.randomUUID())
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.response.items.length()").value(2))
				.andExpect(jsonPath("$.data.response.items[0].albumId").value(702))
				.andExpect(jsonPath("$.data.response.items[0].usedPrice").value(8000));
	}

	@Test
	void appliesOnlyExplicitFallbackMediaAndPreservesBudget() throws Exception {
		var auth = user("ai-room-fallback");
		String roomId = createRoom(auth);
		var candidates = mapper.readTree("""
				{"criteriaChanges":{"mediaType":"LP","maxPrice":50000},"cheaper":false,
				 "candidates":[{"title":"First","artist":"Artist","reason":"첫 번째"}],
				 "fallbackCandidates":[{"title":"Second","artist":"Artist","reason":"두 번째"}]}
				""");
		when(model.generate(anyString(), any())).thenReturn(candidates);
		searchedAlbum(711, "First", MediaType.LP, 60000);
		searchedAlbum(712, "Second", MediaType.CD, 12000);

		sendRoomMessage(roomId, auth, "5만 원 이하 LP 추천", UUID.randomUUID()).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.response.items").isEmpty());
		sendRoomMessage(roomId, auth, "5만 원 이하 LP 없으면 CD로 바꾸지 마", UUID.randomUUID())
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.response.items").isEmpty());
		sendRoomMessage(roomId, auth, "5만 원 이하 LP 없으면 CD로 보여줘", UUID.randomUUID()).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.response.criteria.maxPrice").value(50000))
				.andExpect(jsonPath("$.data.response.criteria.mediaType").value("CD"))
				.andExpect(jsonPath("$.data.response.items[0].albumId").value(712));
	}

	@Test
	void savesOneExplicitlySelectedAlbumToWishlistOnce() throws Exception {
		var owner = users.save(UserEntity.oauth("google", "ai-room-wishlist", null, "ai-room-wishlist", null));
		var auth = jwt().jwt(token -> token.subject(owner.getId().toString()));
		String roomId = createRoom(auth);
		var original = mapper.readTree("""
				{"criteriaChanges":{},"cheaper":false,"candidates":[
				  {"title":"First","artist":"Artist","reason":"첫 번째"},
				  {"title":"Second","artist":"Artist","reason":"두 번째"}
				]}
				""");
		var mutation = mapper.readTree("""
				{"historyReference":{"operation":"SAVE_WISHLIST","cardPosition":2}}
				""");
		var named = mapper.readTree("""
				{"historyReference":{"operation":"SAVE_WISHLIST","query":"Second"}}
				""");
		var denied = mapper.readTree("""
				{"historyReference":{"operation":"SAVE_WISHLIST","turnNumber":1,"cardPosition":1}}
				""");
		var ambiguous = mapper.readTree("""
				{"historyReference":{"operation":"SAVE_WISHLIST"}}
				""");
		when(model.generate(anyString(), any())).thenReturn(original, ambiguous, mutation, named, denied, denied);
		searchedAlbum(721, "First", MediaType.CD, 18000);
		searchedAlbum(722, "Second", MediaType.CD, 24000);
		when(catalog.findCollectionAlbum(722L)).thenReturn(Optional.of(
				new CatalogAlbum(722, "Second", "Artist", MediaType.CD, null, null, null, null, null,
				"가요>인디", 24000, 24000, null, null, null, "MUSIC", "판매중", 0, 0, false, null, 0, null)));

		sendRoomMessage(roomId, auth, "음반 추천", UUID.randomUUID()).andExpect(status().isCreated());
		sendRoomMessage(roomId, auth, "위시리스트에 담아줘", UUID.randomUUID()).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.response.items.length()").value(2));
		assertThat(collections.findByUserIdAndStatus(owner.getId(), CollectionStatus.WISHLIST)).isEmpty();
		sendRoomMessage(roomId, auth, "두 번째 음반 위시리스트에 담아줘", UUID.randomUUID()).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.response.items[0].albumId").value(722))
				.andExpect(jsonPath("$.data.response.items[0].wishlisted").value(true));
		sendRoomMessage(roomId, auth, "Second 위시리스트에 저장해줘", UUID.randomUUID()).andExpect(status().isCreated());
		sendRoomMessage(roomId, auth, "위시리스트에 저장하지 마", UUID.randomUUID()).andExpect(status().isCreated());
		sendRoomMessage(roomId, auth, "First를 위시리스트에 담는 방법 설명해줘", UUID.randomUUID())
				.andExpect(status().isCreated());
		assertThat(collections.findByUserIdAndStatus(owner.getId(), CollectionStatus.WISHLIST))
				.extracting(item -> item.getAladinItemId()).containsExactly(722L);
	}

	private String createRoom(RequestPostProcessor auth) throws Exception {
		var result = mvc.perform(post("/api/v1/ai/conversations").with(auth)).andExpect(status().isCreated()).andReturn();
		return mapper.readTree(result.getResponse().getContentAsByteArray()).path("data").path("conversationId").asText();
	}

	private ResultActions sendRoomMessage(
			String roomId, RequestPostProcessor auth, String text, UUID clientId) throws Exception {
		return mvc.perform(post("/api/v1/ai/conversations/{id}/messages", roomId).with(auth)
				.contentType("application/json").content(mapper.writeValueAsString(
						Map.of("text", text, "clientMessageId", clientId))));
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
