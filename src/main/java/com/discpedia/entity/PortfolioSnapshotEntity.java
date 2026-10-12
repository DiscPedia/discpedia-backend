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
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "portfolio_snapshots", uniqueConstraints = @UniqueConstraint(
		name = "uk_portfolio_user_date", columnNames = {"user_id", "snapshot_date"}))
public class PortfolioSnapshotEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@Column(name = "snapshot_date", nullable = false)
	private LocalDate snapshotDate;

	@Column(name = "total_value", nullable = false)
	private long totalValue;

	@Column(name = "owned_count", nullable = false)
	private int ownedCount;

	@Column(name = "fallback_count", nullable = false)
	private int fallbackCount;

	@Column(name = "recorded_at", nullable = false)
	private Instant recordedAt;

	public static PortfolioSnapshotEntity create(UserEntity user, LocalDate date,
			long totalValue, int ownedCount, int fallbackCount, Instant recordedAt) {
		PortfolioSnapshotEntity snapshot = new PortfolioSnapshotEntity();
		snapshot.user = user;
		snapshot.snapshotDate = date;
		snapshot.updateValue(totalValue, ownedCount, fallbackCount, recordedAt);
		return snapshot;
	}

	public void updateValue(long totalValue, int ownedCount, int fallbackCount, Instant recordedAt) {
		if (totalValue < 0 || ownedCount < 0 || fallbackCount < 0 || fallbackCount > ownedCount) {
			throw new IllegalArgumentException("Invalid portfolio value");
		}
		this.totalValue = totalValue;
		this.ownedCount = ownedCount;
		this.fallbackCount = fallbackCount;
		this.recordedAt = recordedAt;
	}
}
