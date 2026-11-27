package com.discpedia.entity;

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
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "ai_weekly_recommendation_items", uniqueConstraints = {
		@UniqueConstraint(name = "uk_ai_rec_item_position", columnNames = {"set_id", "position"}),
		@UniqueConstraint(name = "uk_ai_rec_item_album", columnNames = {"set_id", "album_id"})
})
public class AiRecommendationItemEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "set_id", nullable = false)
	private AiRecommendationSetEntity recommendationSet;

	@Column(name = "album_id", nullable = false)
	private long albumId;

	@Column(nullable = false)
	private int position;

	@Column(nullable = false, length = 512)
	private String title;

	@Column(name = "artist_name", nullable = false, length = 512)
	private String artistName;

	@Column(name = "cover_image_url", length = 2048)
	private String coverImageUrl;

	@Enumerated(EnumType.STRING)
	@Column(name = "media_type", nullable = false, length = 12)
	private MediaType mediaType;

	@Column(name = "sale_price")
	private Integer salePrice;

	@Column(name = "used_price")
	private Integer usedPrice;

	@Column(name = "used_price_observed_date")
	private LocalDate usedPriceObservedDate;

	@Column(name = "price_checked_at", nullable = false)
	private Instant priceCheckedAt;

	@Column(nullable = false, length = 400)
	private String reason;

	public static AiRecommendationItemEntity create(AiRecommendationSetEntity set, int position, long albumId,
			String title, String artistName, String coverImageUrl, MediaType mediaType, Integer salePrice,
			Integer usedPrice, LocalDate usedPriceObservedDate, Instant priceCheckedAt, String reason) {
		var item = new AiRecommendationItemEntity();
		item.recommendationSet = set;
		item.position = position;
		item.albumId = albumId;
		item.title = title;
		item.artistName = artistName;
		item.coverImageUrl = coverImageUrl;
		item.mediaType = mediaType;
		item.salePrice = salePrice;
		item.usedPrice = usedPrice;
		item.usedPriceObservedDate = usedPriceObservedDate;
		item.priceCheckedAt = priceCheckedAt;
		item.reason = reason;
		return item;
	}
}
