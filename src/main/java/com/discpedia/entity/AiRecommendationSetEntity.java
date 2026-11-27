package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "ai_weekly_recommendation_sets",
		uniqueConstraints = @UniqueConstraint(name = "uk_ai_rec_user_week", columnNames = {"user_id", "week_start"}),
		indexes = @Index(name = "ix_ai_rec_week_user", columnList = "week_start, user_id"))
public class AiRecommendationSetEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@Column(name = "week_start", nullable = false)
	private LocalDate weekStart;

	@Column(name = "taste_summary", nullable = false, length = 400)
	private String tasteSummary;

	@Column(name = "taste_tags", nullable = false, length = 400)
	private String tasteTags;

	@Column(name = "owned_count", nullable = false)
	private int ownedCount;

	@Column(name = "review_count", nullable = false)
	private int reviewCount;

	@Column(name = "wishlist_count", nullable = false)
	private int wishlistCount;

	@Column(name = "generated_at", nullable = false)
	private Instant generatedAt;

	@Column(nullable = false)
	private long version;

	public static AiRecommendationSetEntity create(UserEntity user, LocalDate weekStart) {
		var set = new AiRecommendationSetEntity();
		set.user = user;
		set.weekStart = weekStart;
		return set;
	}

	public void publish(String summary, List<String> tags, int owned, int reviews, int wishlist, Instant now) {
		tasteSummary = summary;
		tasteTags = String.join("\n", tags.stream().map(tag -> tag.replace('\n', ' ').replace('\r', ' ')).toList());
		ownedCount = owned;
		reviewCount = reviews;
		wishlistCount = wishlist;
		generatedAt = now;
		version++;
	}

	public List<String> tags() {
		return tasteTags.lines().toList();
	}
}
