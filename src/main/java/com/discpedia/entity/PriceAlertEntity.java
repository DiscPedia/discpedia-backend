package com.discpedia.entity;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.P2ApiEnums.PriceAlertCondition;
import com.discpedia.dto.v1.P2ApiEnums.PriceAlertRepeatPolicy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "price_alerts", indexes = {
		@Index(name = "ix_price_alerts_user_updated", columnList = "user_id, updated_at, id"),
		@Index(name = "ix_price_alerts_album_active", columnList = "album_id, active")
})
public class PriceAlertEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, updatable = false)
	private UserEntity user;

	@Column(name = "album_id", nullable = false, updatable = false)
	private long albumId;

	@Column(nullable = false, length = 300)
	private String albumTitle;

	@Column(nullable = false, length = 300)
	private String albumArtist;

	@Column(length = 1000)
	private String albumCoverUrl;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private MediaType albumMediaType;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private MusicGenre albumGenre;

	@Enumerated(EnumType.STRING)
	@Column(name = "condition_type", nullable = false, length = 24)
	private PriceAlertCondition condition;

	private Integer targetPrice;

	@Column(precision = 38, scale = 18)
	private BigDecimal changeRateThreshold;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private PriceAlertRepeatPolicy repeatPolicy;

	@Column(nullable = false)
	private boolean active;

	private Instant lastTriggeredAt;

	private LocalDate lastEvaluatedDate;

	@Column(columnDefinition = "boolean default false", nullable = false)
	private boolean conditionMatched;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	public static PriceAlertEntity create(UserEntity user, long albumId, String title, String artist, String coverUrl,
			MediaType mediaType, MusicGenre genre, PriceAlertCondition condition, Integer targetPrice,
			BigDecimal changeRateThreshold, PriceAlertRepeatPolicy repeatPolicy, boolean active, Instant now) {
		var alert = new PriceAlertEntity();
		alert.user = user;
		alert.albumId = albumId;
		alert.albumTitle = title;
		alert.albumArtist = artist;
		alert.albumCoverUrl = coverUrl;
		alert.albumMediaType = mediaType;
		alert.albumGenre = genre;
		alert.condition = condition;
		alert.targetPrice = targetPrice;
		alert.changeRateThreshold = changeRateThreshold;
		alert.repeatPolicy = repeatPolicy;
		alert.active = active;
		alert.createdAt = now;
		alert.updatedAt = now;
		return alert;
	}

	public void update(PriceAlertCondition condition, Integer price, BigDecimal rate, PriceAlertRepeatPolicy repeat,
			boolean active, Instant now) {
		boolean criteriaChanged = this.condition != condition
				|| !Objects.equals(targetPrice, price) || !sameRate(changeRateThreshold, rate);
		if (criteriaChanged) {
			lastTriggeredAt = null;
			lastEvaluatedDate = null;
		}
		if (criteriaChanged || (!this.active && active)) {
			conditionMatched = false;
		}
		if (criteriaChanged || repeatPolicy != repeat || this.active != active) {
			updatedAt = now;
		}
		this.condition = condition;
		this.targetPrice = price;
		this.changeRateThreshold = rate;
		this.repeatPolicy = repeat;
		this.active = active;
	}

	public boolean evaluate(LocalDate date, boolean matched, Instant now) {
		if (!active || (lastEvaluatedDate != null && !date.isAfter(lastEvaluatedDate))) {
			return false;
		}
		lastEvaluatedDate = date;
		boolean triggered = matched && !conditionMatched;
		conditionMatched = matched;
		if (triggered) {
			lastTriggeredAt = now;
			active = repeatPolicy == PriceAlertRepeatPolicy.REPEAT;
		}
		return triggered;
	}

	private static boolean sameRate(BigDecimal saved, BigDecimal requested) {
		return saved == null ? requested == null : requested != null && saved.compareTo(requested) == 0;
	}
}
