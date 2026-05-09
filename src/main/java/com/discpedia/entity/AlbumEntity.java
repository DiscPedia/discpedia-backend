package com.discpedia.entity;

import com.discpedia.dto.v1.ApiEnums.AlbumStatus;
import com.discpedia.dto.v1.ApiEnums.Genre;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "albums")
public class AlbumEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 300)
	private String title;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "artist_id", nullable = false)
	private ArtistEntity artist;

	@Column(name = "release_date")
	private LocalDate releaseDate;

	@Enumerated(EnumType.STRING)
	@Column(name = "media_type", nullable = false, length = 20)
	private MediaType mediaType;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private Genre genre;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private AlbumStatus status;

	@Column(name = "cover_image_url", length = 1000)
	private String coverImageUrl;

	@Column(name = "list_price", nullable = false)
	private int listPrice;

	@Column(name = "sale_price", nullable = false)
	private int salePrice;

	@Column(name = "category_path", length = 500)
	private String categoryPath;

	@Column(columnDefinition = "TEXT")
	private String specifications;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	private AlbumEntity(
			String title,
			ArtistEntity artist,
			LocalDate releaseDate,
			MediaType mediaType,
			Genre genre,
			AlbumStatus status,
			String coverImageUrl,
			int listPrice,
			int salePrice,
			String categoryPath,
			String specifications) {
		this.title = title;
		this.artist = artist;
		this.releaseDate = releaseDate;
		this.mediaType = mediaType;
		this.genre = genre;
		this.status = status;
		this.coverImageUrl = coverImageUrl;
		this.listPrice = listPrice;
		this.salePrice = salePrice;
		this.categoryPath = categoryPath;
		this.specifications = specifications;
		Instant now = Instant.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	public static AlbumEntity create(
			String title,
			ArtistEntity artist,
			LocalDate releaseDate,
			MediaType mediaType,
			Genre genre,
			AlbumStatus status,
			String coverImageUrl,
			int listPrice,
			int salePrice,
			String categoryPath,
			String specifications) {
		return new AlbumEntity(
				title,
				artist,
				releaseDate,
				mediaType,
				genre,
				status,
				coverImageUrl,
				listPrice,
				salePrice,
				categoryPath,
				specifications);
	}
}
