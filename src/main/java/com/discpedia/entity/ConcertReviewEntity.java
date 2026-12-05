package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "concert_reviews",
		uniqueConstraints = @UniqueConstraint(name = "uk_concert_reviews_record", columnNames = "concert_record_id"))
public class ConcertReviewEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "concert_record_id", nullable = false, updatable = false)
	private ConcertRecordEntity concertRecord;

	@Column(nullable = false)
	private int rating;

	@Column(nullable = false, length = 5000)
	private String content;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	public static ConcertReviewEntity create(ConcertRecordEntity record, int rating, String content, Instant now) {
		var review = new ConcertReviewEntity();
		review.concertRecord = record;
		review.createdAt = now;
		review.update(rating, content, now);
		return review;
	}

	public void update(int rating, String content, Instant now) {
		this.rating = rating;
		this.content = content;
		this.updatedAt = now;
	}
}
