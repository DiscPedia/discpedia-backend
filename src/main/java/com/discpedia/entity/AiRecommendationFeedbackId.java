package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Embeddable
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AiRecommendationFeedbackId implements Serializable {

	@Column(name = "user_id")
	private Long userId;

	@Column(name = "album_id")
	private Long albumId;

	public AiRecommendationFeedbackId(Long userId, Long albumId) {
		this.userId = userId;
		this.albumId = albumId;
	}
}
