package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
		name = "reviews",
		uniqueConstraints = @UniqueConstraint(name = "uk_reviews_user_album", columnNames = {"user_id", "album_id"}))
public class ReviewEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "album_id", nullable = false)
	private AlbumEntity album;

	@Column(nullable = false)
	private double rating;

	@Column(nullable = false, length = 2000)
	private String content;

	@Column(name = "like_count", nullable = false)
	private int likeCount;

	@Column(name = "comment_count", nullable = false)
	private int commentCount;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	private ReviewEntity(UserEntity user, AlbumEntity album, double rating, String content) {
		this.user = user;
		this.album = album;
		this.likeCount = 0;
		this.commentCount = 0;
		update(rating, content);
		this.createdAt = this.updatedAt;
	}

	public static ReviewEntity create(UserEntity user, AlbumEntity album, double rating, String content) {
		return new ReviewEntity(user, album, rating, content);
	}

	public void update(double rating, String content) {
		this.rating = rating;
		this.content = content;
		this.updatedAt = Instant.now();
	}

	public void incrementLikeCount() {
		this.likeCount++;
		this.updatedAt = Instant.now();
	}

	public void decrementLikeCount() {
		if (this.likeCount > 0) {
			this.likeCount--;
			this.updatedAt = Instant.now();
		}
	}
}
