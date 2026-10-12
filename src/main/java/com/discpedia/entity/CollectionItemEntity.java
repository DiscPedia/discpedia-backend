package com.discpedia.entity;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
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
@Table(name = "collection_items")
public class CollectionItemEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@Column(name = "aladin_item_id", nullable = false)
	private Long aladinItemId;

	@Column(name = "album_title", nullable = false, length = 300)
	private String albumTitle;

	@Column(name = "album_artist_name", nullable = false, length = 300)
	private String albumArtistName;

	@Column(name = "album_release_date", length = 50)
	private String albumReleaseDate;

	@Enumerated(EnumType.STRING)
	@Column(name = "album_media_type", nullable = false, length = 20)
	private MediaType albumMediaType;

	@Column(name = "album_category_path", length = 500)
	private String albumCategoryPath;

	@Enumerated(EnumType.STRING)
	@Column(name = "album_genre", length = 30)
	private MusicGenre albumGenre;

	@Column(name = "album_cover_image_url", length = 1000)
	private String albumCoverImageUrl;

	@Column(name = "album_list_price", nullable = false)
	private int albumListPrice;

	@Column(name = "album_sale_price", nullable = false)
	private int albumSalePrice;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private CollectionStatus status;

	@Enumerated(EnumType.STRING)
	@Column(name = "condition_value", nullable = false, length = 30)
	private AlbumCondition condition;

	@Column(name = "purchase_price", nullable = false)
	private int purchasePrice;

	@Column(name = "current_estimated_price", nullable = false)
	private int currentEstimatedPrice;

	@Column(name = "purchase_date")
	private LocalDate purchaseDate;

	@Column(name = "purchase_place", length = 150)
	private String purchasePlace;

	@Column(length = 1000)
	private String memo;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	private CollectionItemEntity(
			UserEntity user,
			Long aladinItemId,
			String albumTitle,
			String albumArtistName,
			String albumReleaseDate,
			MediaType albumMediaType,
			String albumCategoryPath,
			String albumCoverImageUrl,
			int albumListPrice,
			int albumSalePrice,
			CollectionStatus status,
			AlbumCondition condition,
			int purchasePrice,
			LocalDate purchaseDate,
			String purchasePlace,
			String memo) {
		this.user = user;
		this.aladinItemId = aladinItemId;
		this.albumTitle = albumTitle;
		this.albumArtistName = albumArtistName;
		this.albumReleaseDate = albumReleaseDate;
		this.albumMediaType = albumMediaType;
		this.albumCategoryPath = albumCategoryPath;
		this.albumCoverImageUrl = albumCoverImageUrl;
		this.albumListPrice = albumListPrice;
		this.albumSalePrice = albumSalePrice;
		update(status, condition, purchasePrice, purchaseDate, purchasePlace, memo);
		this.createdAt = this.updatedAt;
	}

	public static CollectionItemEntity create(
			UserEntity user,
			Long aladinItemId,
			String albumTitle,
			String albumArtistName,
			String albumReleaseDate,
			MediaType albumMediaType,
			String albumCategoryPath,
			String albumCoverImageUrl,
			int albumListPrice,
			int albumSalePrice,
			CollectionStatus status,
			AlbumCondition condition,
			int purchasePrice,
			LocalDate purchaseDate,
			String purchasePlace,
			String memo) {
		return new CollectionItemEntity(
				user,
				aladinItemId,
				albumTitle,
				albumArtistName,
				albumReleaseDate,
				albumMediaType,
				albumCategoryPath,
				albumCoverImageUrl,
				albumListPrice,
				albumSalePrice,
				status,
				condition,
				purchasePrice,
				purchaseDate,
				purchasePlace,
				memo);
	}

	public void update(
			CollectionStatus status,
			AlbumCondition condition,
			int purchasePrice,
			LocalDate purchaseDate,
			String purchasePlace,
			String memo) {
		this.status = status;
		this.condition = condition;
		this.purchasePrice = purchasePrice;
		this.currentEstimatedPrice = Math.max(purchasePrice, marketPrice());
		this.purchaseDate = purchaseDate;
		this.purchasePlace = purchasePlace;
		this.memo = memo;
		this.updatedAt = Instant.now();
	}

	public void classifyGenre(Integer categoryId) {
		this.albumGenre = MusicGenre.fromCategory(categoryId, albumCategoryPath);
	}

	public MusicGenre resolvedGenre() {
		return albumGenre == null ? MusicGenre.fromCategory(null, albumCategoryPath) : albumGenre;
	}

	private int marketPrice() {
		return albumSalePrice > 0 ? albumSalePrice : albumListPrice;
	}
}
