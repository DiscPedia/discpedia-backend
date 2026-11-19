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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "push_deliveries",
		uniqueConstraints = @UniqueConstraint(name = "uk_push_delivery", columnNames = {"notification_id", "device_id"}),
		indexes = @Index(name = "ix_push_delivery_due", columnList = "completed_at, next_attempt_at"))
public class PushDeliveryEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "notification_id", nullable = false, updatable = false)
	private NotificationEntity notification;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "device_id", nullable = false, updatable = false)
	private PushDeviceEntity device;

	@Column(name = "next_attempt_at", nullable = false)
	private Instant nextAttemptAt;

	@Column(name = "attempt_count", nullable = false)
	private int attemptCount;

	@Column(name = "completed_at")
	private Instant completedAt;

	private PushDeliveryEntity(NotificationEntity notification, PushDeviceEntity device, Instant dueAt) {
		this.notification = notification;
		this.device = device;
		this.nextAttemptAt = dueAt;
	}

	public static PushDeliveryEntity schedule(NotificationEntity notification, PushDeviceEntity device, Instant dueAt) {
		return new PushDeliveryEntity(notification, device, dueAt);
	}

	public void complete(Instant now) {
		completedAt = now;
	}

	public void retryAt(Instant time) {
		nextAttemptAt = time;
	}
}
