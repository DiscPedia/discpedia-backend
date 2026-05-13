package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Embeddable
public class ReviewLikeId implements Serializable {

	@Column(name = "user_id")
	private Long userId;

	@Column(name = "review_id")
	private Long reviewId;

	public ReviewLikeId(Long userId, Long reviewId) {
		this.userId = userId;
		this.reviewId = reviewId;
	}
}
