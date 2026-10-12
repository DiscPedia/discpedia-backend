package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "market_price_snapshots", uniqueConstraints = @UniqueConstraint(
		name = "uk_market_price_album_date", columnNames = {"aladin_item_id", "snapshot_date"}))
public class MarketPriceSnapshotEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "aladin_item_id", nullable = false)
	private Long aladinItemId;

	@Column(name = "snapshot_date", nullable = false)
	private LocalDate snapshotDate;

	@Column(name = "representative_price")
	private Integer representativePrice;

	@Column(name = "listing_count", nullable = false)
	private int listingCount;

	@Column(name = "fetched_at", nullable = false)
	private Instant fetchedAt;

	public static MarketPriceSnapshotEntity create(
			Long albumId, LocalDate date, Integer price, int listingCount, Instant fetchedAt) {
		if (listingCount < 0 || (price != null && (price <= 0 || listingCount == 0))
				|| (price == null && listingCount != 0)) {
			throw new IllegalArgumentException("Invalid market price snapshot");
		}
		MarketPriceSnapshotEntity snapshot = new MarketPriceSnapshotEntity();
		snapshot.aladinItemId = albumId;
		snapshot.snapshotDate = date;
		snapshot.representativePrice = price;
		snapshot.listingCount = listingCount;
		snapshot.fetchedAt = fetchedAt;
		return snapshot;
	}
}
