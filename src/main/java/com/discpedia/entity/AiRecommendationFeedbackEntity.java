package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "ai_recommendation_feedback")
public class AiRecommendationFeedbackEntity {

	public enum Action {
		DISMISSED
	}

	@EmbeddedId
	private AiRecommendationFeedbackId id;

	@MapsId("userId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Action action;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	public static AiRecommendationFeedbackEntity dismissed(UserEntity user, long albumId, Instant now) {
		var feedback = new AiRecommendationFeedbackEntity();
		feedback.id = new AiRecommendationFeedbackId(user.getId(), albumId);
		feedback.user = user;
		feedback.action = Action.DISMISSED;
		feedback.createdAt = now;
		return feedback;
	}
}
