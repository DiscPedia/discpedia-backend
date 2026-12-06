package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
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
@Table(name = "review_likes")
public class ReviewLikeEntity {

	@EmbeddedId
	private ReviewLikeId id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("userId")
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("reviewId")
	@JoinColumn(name = "review_id", nullable = false)
	private ReviewEntity review;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false, columnDefinition = "boolean default true")
	private boolean active = true;

	public void reactivate() {
		active = true;
	}

	private ReviewLikeEntity(UserEntity user, ReviewEntity review) {
		this.id = new ReviewLikeId(user.getId(), review.getId());
		this.user = user;
		this.review = review;
		this.createdAt = Instant.now();
	}

	public static ReviewLikeEntity create(UserEntity user, ReviewEntity review) {
		return new ReviewLikeEntity(user, review);
	}
}
