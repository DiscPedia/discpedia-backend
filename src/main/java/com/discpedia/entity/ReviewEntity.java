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
		uniqueConstraints = @UniqueConstraint(
				name = "uk_reviews_user_spotify_album",
				columnNames = {"user_id", "spotify_album_id"}))
public class ReviewEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@Column(name = "spotify_album_id", nullable = false, length = 80)
	private String spotifyAlbumId;

	@Column(name = "album_title", nullable = false, length = 300)
	private String albumTitle;

	@Column(name = "album_artist_name", nullable = false, length = 300)
	private String albumArtistName;

	@Column(name = "album_cover_image_url", length = 1000)
	private String albumCoverImageUrl;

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

	private ReviewEntity(
			UserEntity user,
			String spotifyAlbumId,
			String albumTitle,
			String albumArtistName,
			String albumCoverImageUrl,
			double rating,
			String content) {
		this.user = user;
		this.spotifyAlbumId = spotifyAlbumId;
		this.albumTitle = albumTitle;
		this.albumArtistName = albumArtistName;
		this.albumCoverImageUrl = albumCoverImageUrl;
		this.likeCount = 0;
		this.commentCount = 0;
		update(rating, content);
		this.createdAt = this.updatedAt;
	}

	public static ReviewEntity create(
			UserEntity user,
			String spotifyAlbumId,
			String albumTitle,
			String albumArtistName,
			String albumCoverImageUrl,
			double rating,
			String content) {
		return new ReviewEntity(user, spotifyAlbumId, albumTitle, albumArtistName, albumCoverImageUrl, rating, content);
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
