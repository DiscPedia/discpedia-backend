package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "ai_conversations", indexes = @Index(name = "ix_ai_conversations_owner",
		columnList = "user_id, updated_at, id"))
public class AiConversationEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(name = "last_turn_number", nullable = false)
	private int lastTurnNumber;

	@Column(name = "compacted_through", nullable = false)
	private int compactedThrough;

	@Column(name = "context_summary", length = 2400)
	private String contextSummary;

	public static AiConversationEntity create(UserEntity user, Instant now) {
		var conversation = new AiConversationEntity();
		conversation.user = user;
		conversation.createdAt = now;
		conversation.updatedAt = now;
		return conversation;
	}

	public void appendTurn(Instant now, int compactedThrough, String contextSummary) {
		lastTurnNumber++;
		updatedAt = now;
		this.compactedThrough = compactedThrough;
		this.contextSummary = contextSummary;
	}
}
