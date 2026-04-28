package com.discpedia.entity;

import com.discpedia.service.AladinMusicReleaseItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
		name = "aladin_music_releases",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_aladin_music_releases_isbn13", columnNames = "isbn13"),
				@UniqueConstraint(name = "uk_aladin_music_releases_item_id", columnNames = "item_id")
		})
public class AladinMusicReleaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(length = 500)
	private String title;

	@Column(length = 1000)
	private String link;

	@Column(length = 500)
	private String author;

	@Column(name = "pub_date", length = 30)
	private String pubDate;

	@Column(columnDefinition = "TEXT")
	private String description;

	@Column(length = 20)
	private String isbn;

	@Column(length = 20)
	private String isbn13;

	@Column(name = "item_id")
	private Long itemId;

	@Column(name = "price_sales")
	private Integer priceSales;

	@Column(name = "price_standard")
	private Integer priceStandard;

	@Column(name = "mall_type", length = 50)
	private String mallType;

	@Column(name = "stock_status", length = 100)
	private String stockStatus;

	private Integer mileage;

	@Column(length = 1000)
	private String cover;

	@Column(name = "category_id")
	private Integer categoryId;

	@Column(name = "category_name", length = 500)
	private String categoryName;

	@Column(length = 255)
	private String publisher;

	@Column(name = "sales_point")
	private Integer salesPoint;

	private Boolean adult;

	@Column(name = "fixed_price")
	private Boolean fixedPrice;

	@Column(name = "customer_review_rank")
	private Integer customerReviewRank;

	@Column(name = "best_duration", length = 100)
	private String bestDuration;

	@Column(name = "best_rank")
	private Integer bestRank;

	@Column(name = "sub_info", columnDefinition = "TEXT")
	private String subInfo;

	@Column(name = "latest_item", nullable = false)
	private boolean latestItem;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	private AladinMusicReleaseEntity(AladinMusicReleaseItem item, String subInfo, boolean latestItem) {
		this.title = item.title();
		this.link = item.link();
		this.author = item.author();
		this.pubDate = item.pubDate();
		this.description = item.description();
		this.isbn = item.isbn();
		this.isbn13 = item.isbn13();
		this.itemId = item.itemId();
		this.priceSales = item.priceSales();
		this.priceStandard = item.priceStandard();
		this.mallType = item.mallType();
		this.stockStatus = item.stockStatus();
		this.mileage = item.mileage();
		this.cover = item.cover();
		this.categoryId = item.categoryId();
		this.categoryName = item.categoryName();
		this.publisher = item.publisher();
		this.salesPoint = item.salesPoint();
		this.adult = item.adult();
		this.fixedPrice = item.fixedPrice();
		this.customerReviewRank = item.customerReviewRank();
		this.bestDuration = item.bestDuration();
		this.bestRank = item.bestRank();
		this.subInfo = subInfo;
		this.latestItem = latestItem;
		this.createdAt = Instant.now();
	}

	public static AladinMusicReleaseEntity from(
			AladinMusicReleaseItem item,
			String subInfo,
			boolean latestItem) {
		return new AladinMusicReleaseEntity(item, subInfo, latestItem);
	}

	public String identityValue() {
		if (isbn13 != null && !isbn13.isBlank()) {
			return isbn13;
		}
		if (itemId != null) {
			return itemId.toString();
		}
		return null;
	}
}
