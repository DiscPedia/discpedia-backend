package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "ai_conversation_turns", uniqueConstraints = {
		@UniqueConstraint(name = "uk_ai_chat_turn", columnNames = {"conversation_id", "turn_number"}),
		@UniqueConstraint(name = "uk_ai_chat_client_message", columnNames = {"conversation_id", "client_message_id"})
})
public class AiConversationTurnEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conversation_id", nullable = false)
	private AiConversationEntity conversation;

	@Column(name = "turn_number", nullable = false)
	private int turnNumber;

	@Column(name = "client_message_id", nullable = false)
	private UUID clientMessageId;

	@Column(name = "user_text", nullable = false, length = 500)
	private String userText;

	@Lob
	@Column(name = "response_json", nullable = false, length = 65_535)
	private String responseJson;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	public static AiConversationTurnEntity create(AiConversationEntity conversation, UUID clientMessageId, String text,
			String responseJson, Instant now) {
		var turn = new AiConversationTurnEntity();
		turn.conversation = conversation;
		turn.turnNumber = conversation.getLastTurnNumber();
		turn.clientMessageId = clientMessageId;
		turn.userText = text;
		turn.responseJson = responseJson;
		turn.createdAt = now;
		return turn;
	}
}
