package com.discpedia.service.ai;

import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1AiDtos.ConversationMessageRequest;
import com.discpedia.dto.v1.V1AiDtos.ConversationMessageResponse;
import com.discpedia.dto.v1.V1AiDtos.ConversationResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiConversationService {

	private final AiConversationStore store;
	private final AiConversationMemory memory;
	private final AiChatService chat;

	public ConversationResponse create(long userId) {
		return store.create(userId);
	}

	public PageResponse<ConversationResponse> list(long userId, int page, int size) {
		return store.list(userId, page, size);
	}

	public PageResponse<ConversationMessageResponse> history(long userId, UUID id, int page, int size) {
		return store.history(userId, id, page, size);
	}

	public ConversationMessageResponse send(long userId, UUID id, ConversationMessageRequest request) {
		var snapshot = store.snapshot(userId, id, request);
		if (snapshot.replay().isPresent()) {
			return snapshot.replay().get();
		}

		var messages = snapshot.messages();
		var previous = messages.isEmpty() ? AiSearchCriteria.EMPTY : messages.get(messages.size() - 1).response().criteria();
		var context = memory.prepare(snapshot.summary(), snapshot.compactedThrough(), messages);
		var response = chat.recommendWithHistory(userId, id, snapshot.lastTurn(), request.text(), previous, context);
		return store.append(userId, id, request, snapshot.lastTurn(), context, response);
	}
}
