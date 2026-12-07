package com.discpedia.entity;

import com.discpedia.dto.v1.P2ApiEnums.NotificationType;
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
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "album_notifications",
		uniqueConstraints = @UniqueConstraint(name = "uk_notifications_album_event",
				columnNames = {"user_id", "type", "album_id", "event_key"}),
		indexes = {
				@Index(name = "ix_notifications_due", columnList = "published_at, scheduled_at"),
				@Index(name = "ix_notifications_inbox", columnList = "user_id, published_at, id")})
public class NotificationEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, updatable = false)
	private UserEntity user;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false, length = 30)
	private NotificationType type;

	@Column(name = "album_id", nullable = false, updatable = false)
	private long albumId;

	@Column(name = "review_id", updatable = false)
	private Long reviewId;

	public String deepLink() {
		String albumLink = "discpedia://albums/" + albumId;
		return reviewId == null ? albumLink : albumLink + "?reviewId=" + reviewId;
	}

	@Column(name = "event_key", nullable = false, updatable = false, columnDefinition = "varchar(64) default 'album'")
	private String eventKey = "album";

	@Column(nullable = false, updatable = false, length = 100)
	private String title;

	@Column(nullable = false, updatable = false, length = 500)
	private String body;

	@Column(name = "image_url", updatable = false, length = 1000)
	private String imageUrl;

	@Column(name = "scheduled_at", nullable = false, updatable = false)
	private Instant scheduledAt;

	@Column(name = "published_at")
	private Instant publishedAt;

	@Column(name = "read_at")
	private Instant readAt;

	private NotificationEntity(UserEntity user, NotificationType type, long albumId, String title, String body,
			String imageUrl, Instant scheduledAt) {
		this.user = user;
		this.type = type;
		this.albumId = albumId;
		this.title = title;
		this.body = body;
		this.imageUrl = imageUrl;
		this.scheduledAt = scheduledAt;
	}

	public static NotificationEntity schedule(UserEntity user, NotificationType type, long albumId, String title,
			String body, String imageUrl, Instant scheduledAt) {
		return new NotificationEntity(user, type, albumId, title, body, imageUrl, scheduledAt);
	}

	public static NotificationEntity forPriceAlert(UserEntity user, NotificationType type, long albumId,
			String title, String body, String imageUrl, Instant now, String eventKey) {
		var notification = schedule(user, type, albumId, title, body, imageUrl, now);
		notification.eventKey = eventKey;
		notification.publish(now);
		return notification;
	}

	public static NotificationEntity forReviewLike(ReviewEntity review, UserEntity actor, Instant now) {
		String suffix = "님이 내 리뷰에 좋아요를 눌렀어요";
		String nickname = actor.getNickname();
		int limit = 100 - suffix.length();
		if (nickname.codePointCount(0, nickname.length()) > limit) {
			nickname = nickname.substring(0, nickname.offsetByCodePoints(0, limit - 1)) + "…";
		}
		var notification = schedule(review.getUser(), NotificationType.REVIEW_LIKE, review.getAladinItemId(),
				nickname + suffix, review.getAlbumTitle(), review.getAlbumCoverImageUrl(), now);
		notification.eventKey = "like:" + review.getId() + ":" + actor.getId();
		notification.reviewId = review.getId();
		notification.publish(now);
		return notification;
	}

	public static String reviewLikeEventKeyPatternByActor(long actorId) {
		return "like:%:" + actorId;
	}

	public void publish(Instant now) {
		publishedAt = now;
	}

	public void markRead(Instant now) {
		if (readAt == null) {
			readAt = now;
		}
	}
}
