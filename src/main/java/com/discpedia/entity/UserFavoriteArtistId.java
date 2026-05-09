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
public class UserFavoriteArtistId implements Serializable {

	@Column(name = "user_id")
	private Long userId;

	@Column(name = "artist_id")
	private Long artistId;

	public UserFavoriteArtistId(Long userId, Long artistId) {
		this.userId = userId;
		this.artistId = artistId;
	}
}
