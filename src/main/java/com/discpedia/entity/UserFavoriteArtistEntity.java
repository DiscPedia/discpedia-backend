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
@Table(name = "user_favorite_artists")
public class UserFavoriteArtistEntity {

	@EmbeddedId
	private UserFavoriteArtistId id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("userId")
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("artistId")
	@JoinColumn(name = "artist_id", nullable = false)
	private ArtistEntity artist;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	private UserFavoriteArtistEntity(UserEntity user, ArtistEntity artist) {
		this.id = new UserFavoriteArtistId(user.getId(), artist.getId());
		this.user = user;
		this.artist = artist;
		this.createdAt = Instant.now();
	}

	public static UserFavoriteArtistEntity create(UserEntity user, ArtistEntity artist) {
		return new UserFavoriteArtistEntity(user, artist);
	}
}
