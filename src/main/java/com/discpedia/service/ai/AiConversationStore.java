package com.discpedia.service.ai;

import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1AiDtos.ChatResponse;
import com.discpedia.dto.v1.V1AiDtos.ConversationMessageRequest;
import com.discpedia.dto.v1.V1AiDtos.ConversationMessageResponse;
import com.discpedia.dto.v1.V1AiDtos.ConversationResponse;
import com.discpedia.dto.v1.V1AiDtos.RecommendationCard;
import com.discpedia.entity.AiConversationEntity;
import com.discpedia.entity.AiConversationTurnEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.AiConversationRepository;
import com.discpedia.repository.AiConversationTurnRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.ai.AiConversationActions.Reply;
import com.discpedia.service.ai.AiConversationActions.Target;
import com.discpedia.service.v1.V1CollectionService;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
class AiConversationStore {

	private static final PageRequest SEARCH_PAGE = PageRequest.of(0, 25);

	private final AiConversationRepository conversations;
	private final AiConversationTurnRepository turns;
	private final UserRepository users;
	private final V1CollectionService collections;
	private final ObjectMapper mapper;
	private final Clock clock;

	@Transactional
	public ConversationResponse create(long userId) {
		var owner = users.findById(userId)
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		return toConversation(conversations.save(AiConversationEntity.create(owner, clock.instant())));
	}

	@Transactional(readOnly = true)
	public PageResponse<ConversationResponse> list(long userId, int page, int size) {
		return pageResponse(conversations.findByUserIdOrderByUpdatedAtDescIdDesc(userId, PageRequest.of(page, size))
				.map(AiConversationStore::toConversation));
	}

	@Transactional(readOnly = true)
	public PageResponse<ConversationMessageResponse> history(long userId, UUID id, int page, int size) {
		conversation(userId, id);
		return pageResponse(turns.findByConversationIdOrderByTurnNumberDesc(id, PageRequest.of(page, size))
				.map(this::toMessage));
	}

	@Transactional(readOnly = true)
	public Snapshot snapshot(long userId, UUID id, ConversationMessageRequest request) {
		var room = conversation(userId, id);
		var replay = replay(id, request);
		List<ConversationMessageResponse> pendingMemory = replay.isPresent() ? List.of()
				: turns.findByConversationIdAndTurnNumberBetweenOrderByTurnNumberAsc(id,
						room.getCompactedThrough() + 1, room.getLastTurnNumber()).stream().map(this::toMessage).toList();
		return new Snapshot(room.getLastTurnNumber(), room.getCompactedThrough(), room.getContextSummary(),
				pendingMemory, replay);
	}

	@Transactional(readOnly = true)
	public List<RecommendationCard> previousCards(long userId, UUID id, int lastSeenTurn, Target target) {
		conversation(userId, id);
		if (target.turnNumber() != null) {
			if (target.turnNumber() > lastSeenTurn) {
				return List.of();
			}
			return turns.findByConversationIdAndTurnNumber(id, target.turnNumber())
					.map(turn -> matchingCards(turn, target))
					.orElseGet(List::of);
		}
		String term = target.query() == null ? "\"albumid\":" : searchKey(target.query());
		var matches = new LinkedHashMap<Long, RecommendationCard>();
		int nextTurn = lastSeenTurn;
		while (nextTurn > 0 && matches.size() < AiModelOutput.MAX_ITEMS) {
			var batch = turns.searchRecommendationTurns(id, nextTurn, term, SEARCH_PAGE);
			if (batch.isEmpty()) {
				break;
			}
			for (var turn : batch) {
				var cards = matchingCards(turn, target);
				if (target.query() == null && !cards.isEmpty()) {
					return cards;
				}
				cards.forEach(card -> matches.putIfAbsent(card.albumId(), card));
				if (matches.size() >= AiModelOutput.MAX_ITEMS) {
					break;
				}
			}
			nextTurn = batch.get(batch.size() - 1).getTurnNumber() - 1;
		}
		return matches.values().stream().limit(AiModelOutput.MAX_ITEMS).toList();
	}

	private List<RecommendationCard> matchingCards(AiConversationTurnEntity turn, Target target) {
		var cards = mapper.readValue(turn.getResponseJson(), ChatResponse.class).items();
		if (target.cardPosition() != null) {
			int index = target.cardPosition() - 1;
			cards = index < cards.size() ? List.of(cards.get(index)) : List.of();
		}
		String term = target.query() == null ? "" : searchKey(target.query());
		return cards.stream()
				.filter(card -> target.mediaType() == null || card.mediaType() == target.mediaType())
				.filter(card -> searchKey(card.title()).contains(term) || searchKey(card.artistName()).contains(term))
				.toList();
	}

	static String searchKey(String text) {
		return text.toLowerCase(Locale.ROOT).replace(" ", "");
	}

	@Transactional
	public ConversationMessageResponse append(long userId, UUID id, ConversationMessageRequest request, int expectedTurn,
			AiConversationMemory.Context memory, Reply reply) {
		var room = conversations.findLockedByIdAndUserId(id, userId).orElseThrow(AiConversationStore::notFound);
		var replay = replay(id, request);
		if (replay.isPresent()) {
			return replay.get();
		}
		if (room.getLastTurnNumber() != expectedTurn) {
			throw new V1ApiException(HttpStatus.CONFLICT, "AI_CONVERSATION_CHANGED", "Conversation has a newer turn");
		}
		if (reply.wishlistAlbum() != null) {
			collections.addToWishlist(userId, reply.wishlistAlbum());
		}
		ChatResponse response = reply.response();
		var now = clock.instant();
		room.appendTurn(now, memory.compactedThrough(), memory.summary());
		var turn = AiConversationTurnEntity.create(room, request.clientMessageId(), request.text().strip(),
				mapper.writeValueAsString(response), now);
		turns.save(turn);
		return new ConversationMessageResponse(turn.getTurnNumber(), turn.getClientMessageId(), turn.getUserText(), response, now);
	}

	private Optional<ConversationMessageResponse> replay(UUID id, ConversationMessageRequest request) {
		return turns.findByConversationIdAndClientMessageId(id, request.clientMessageId()).map(turn -> {
			if (!turn.getUserText().equals(request.text().strip())) {
				throw new V1ApiException(HttpStatus.CONFLICT, "AI_CONVERSATION_MESSAGE_ID_CONFLICT",
						"Client message ID was already used for different text");
			}
			return toMessage(turn);
		});
	}

	private AiConversationEntity conversation(long userId, UUID id) {
		return conversations.findByIdAndUserId(id, userId).orElseThrow(AiConversationStore::notFound);
	}

	private static V1ApiException notFound() {
		return new V1ApiException(HttpStatus.NOT_FOUND, "AI_CONVERSATION_NOT_FOUND", "Conversation not found");
	}

	private ConversationMessageResponse toMessage(AiConversationTurnEntity turn) {
		return new ConversationMessageResponse(turn.getTurnNumber(), turn.getClientMessageId(), turn.getUserText(),
				mapper.readValue(turn.getResponseJson(), ChatResponse.class), turn.getCreatedAt());
	}

	private static ConversationResponse toConversation(AiConversationEntity room) {
		return new ConversationResponse(room.getId(), room.getLastTurnNumber(), room.getCreatedAt(), room.getUpdatedAt());
	}

	private static <T> PageResponse<T> pageResponse(Page<T> page) {
		return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(),
				page.getTotalPages(), page.hasNext());
	}

	record Snapshot(int lastTurn, int compactedThrough, String summary, List<ConversationMessageResponse> messages,
			Optional<ConversationMessageResponse> replay) {
	}
}
