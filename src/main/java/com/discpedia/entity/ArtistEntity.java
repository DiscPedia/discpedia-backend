package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "artists")
public class ArtistEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 150, unique = true)
	private String name;

	@Column(name = "display_name", nullable = false, length = 150)
	private String displayName;

	@Column(nullable = false, length = 10)
	private String initial;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	private ArtistEntity(String name, String displayName, String initial) {
		this.name = name;
		this.displayName = displayName;
		this.initial = initial;
		this.createdAt = Instant.now();
	}

	public static ArtistEntity create(String name, String displayName, String initial) {
		return new ArtistEntity(name, displayName, initial);
	}
}
