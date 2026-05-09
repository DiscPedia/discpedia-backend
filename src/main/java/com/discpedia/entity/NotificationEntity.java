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
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "notifications")
public class NotificationEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@Column(nullable = false, length = 80)
	private String type;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(nullable = false, length = 1000)
	private String body;

	@Column(name = "target_type", nullable = false, length = 50)
	private String targetType;

	@Column(name = "target_id", nullable = false)
	private long targetId;

	@Column(name = "read_flag", nullable = false)
	private boolean read;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	private NotificationEntity(
			UserEntity user,
			String type,
			String title,
			String body,
			String targetType,
			long targetId) {
		this.user = user;
		this.type = type;
		this.title = title;
		this.body = body;
		this.targetType = targetType;
		this.targetId = targetId;
		this.read = false;
		Instant now = Instant.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	public static NotificationEntity create(
			UserEntity user,
			String type,
			String title,
			String body,
			String targetType,
			long targetId) {
		return new NotificationEntity(user, type, title, body, targetType, targetId);
	}

	public void markAsRead() {
		if (!read) {
			this.read = true;
			this.updatedAt = Instant.now();
		}
	}
}
