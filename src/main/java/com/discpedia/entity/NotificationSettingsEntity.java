package com.discpedia.entity;

import com.discpedia.dto.v1.P2ApiEnums.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "notification_settings")
public class NotificationSettingsEntity {

	@Id
	private Long userId;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private UserEntity user;

	@Column(nullable = false)
	private boolean notificationsEnabled = true;

	@Column(nullable = false)
	private boolean artistNewReleaseEnabled = true;

	@Column(nullable = false)
	private boolean preorderReminderEnabled = true;

	@Column(nullable = false)
	private boolean pushEnabled;

	@Column(nullable = false)
	private boolean priceAlertEnabled;

	@Column(nullable = false, columnDefinition = "boolean default true")
	private boolean reviewLikeEnabled = true;

	private Instant updatedAt;

	private NotificationSettingsEntity(UserEntity user) {
		this.user = user;
	}

	public static NotificationSettingsEntity defaults(UserEntity user) {
		return new NotificationSettingsEntity(user);
	}

	public void update(Boolean notifications, Boolean artistNewRelease, Boolean preorderReminder,
			Boolean push, Boolean priceAlert, Boolean reviewLike, Instant now) {
		if (notifications != null) {
			notificationsEnabled = notifications;
		}
		if (artistNewRelease != null) {
			artistNewReleaseEnabled = artistNewRelease;
		}
		if (preorderReminder != null) {
			preorderReminderEnabled = preorderReminder;
		}
		if (push != null) {
			pushEnabled = push;
		}
		if (priceAlert != null) {
			priceAlertEnabled = priceAlert;
		}
		if (reviewLike != null) {
			reviewLikeEnabled = reviewLike;
		}
		updatedAt = now;
	}

	public boolean allows(NotificationType type) {
		return notificationsEnabled && switch (type) {
			case REVIEW_LIKE -> reviewLikeEnabled;
			case ARTIST_NEW_RELEASE -> artistNewReleaseEnabled;
			case PREORDER_REMINDER -> preorderReminderEnabled;
			case PRICE_TARGET_REACHED, PRICE_CHANGE -> priceAlertEnabled;
		};
	}
}
