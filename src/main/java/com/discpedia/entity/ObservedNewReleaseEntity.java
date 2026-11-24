package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "observed_new_releases")
public class ObservedNewReleaseEntity {

	@Id
	@Column(name = "album_id")
	private Long albumId;

	private ObservedNewReleaseEntity(long albumId) {
		this.albumId = albumId;
	}

	public static ObservedNewReleaseEntity observe(long albumId) {
		return new ObservedNewReleaseEntity(albumId);
	}
}
