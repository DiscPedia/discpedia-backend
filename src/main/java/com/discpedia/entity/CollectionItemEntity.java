package com.discpedia.entity;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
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

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "album_id", nullable = false)
	private AlbumEntity album;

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
			AlbumEntity album,
			CollectionStatus status,
			AlbumCondition condition,
			int purchasePrice,
			LocalDate purchaseDate,
			String purchasePlace,
			String memo) {
		this.user = user;
		this.album = album;
		update(status, condition, purchasePrice, purchaseDate, purchasePlace, memo);
		this.createdAt = this.updatedAt;
	}

	public static CollectionItemEntity create(
			UserEntity user,
			AlbumEntity album,
			CollectionStatus status,
			AlbumCondition condition,
			int purchasePrice,
			LocalDate purchaseDate,
			String purchasePlace,
			String memo) {
		return new CollectionItemEntity(user, album, status, condition, purchasePrice, purchaseDate, purchasePlace, memo);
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
		this.currentEstimatedPrice = Math.max(purchasePrice, album == null ? purchasePrice : album.getSalePrice());
		this.purchaseDate = purchaseDate;
		this.purchasePlace = purchasePlace;
		this.memo = memo;
		this.updatedAt = Instant.now();
	}
}
