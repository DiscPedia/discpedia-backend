package com.discpedia.service.notification;

import com.discpedia.entity.NotificationEntity;
import com.discpedia.entity.PushDeliveryEntity;
import com.discpedia.entity.PushDeviceEntity;
import com.discpedia.repository.NotificationSettingsRepository;
import com.discpedia.repository.PushDeliveryRepository;
import com.discpedia.repository.PushDeviceRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PushOutbox {

	private static final Duration CLAIM_LEASE = Duration.ofMinutes(3);
	private static final Duration MAX_AGE = Duration.ofDays(1);
	private static final int MAX_ATTEMPTS = 5;

	private final Optional<PushGateway> gateway;
	private final PushDeliveryRepository deliveries;
	private final PushDeviceRepository devices;
	private final NotificationSettingsRepository settings;

	void enqueue(List<NotificationEntity> notifications, Instant now) {
		if (notifications.isEmpty() || gateway.isEmpty()) {
			return;
		}
		var userIds = notifications.stream().map(notification -> notification.getUser().getId()).distinct().toList();
		var byUser = devices.findPushEnabledDevices(userIds).stream()
				.collect(Collectors.groupingBy(device -> device.getUser().getId()));
		var scheduled = new ArrayList<PushDeliveryEntity>();
		for (var notification : notifications) {
			for (var device : byUser.getOrDefault(notification.getUser().getId(), List.of())) {
				scheduled.add(PushDeliveryEntity.schedule(notification, device, now));
			}
		}
		deliveries.saveAll(scheduled);
	}

	public List<Long> dueIds(Instant now) {
		return deliveries.findDueIds(now, PageRequest.of(0, 50));
	}

	@Transactional
	public Optional<Claim> claim(long id, Instant now) {
		if (deliveries.claim(id, now, now.plus(CLAIM_LEASE)) == 0) {
			return Optional.empty();
		}
		var delivery = deliveries.findById(id).orElseThrow();
		var device = delivery.getDevice();
		var notification = delivery.getNotification();
		String skipReason = null;
		if (delivery.getAttemptCount() > MAX_ATTEMPTS) {
			skipReason = "attempt_limit";
		}
		else if (!notification.getPublishedAt().plus(MAX_AGE).isAfter(now)) {
			skipReason = "expired";
		}
		else if (!canDeliver(notification, device)) {
			skipReason = "device_or_settings_ineligible";
		}
		if (skipReason != null) {
			log.info("fcm_delivery_skipped deliveryId={} notificationId={} deviceId={} attempt={} reason={}",
					id, notification.getId(), device.getId(), delivery.getAttemptCount(), skipReason);
			delivery.complete(now);
			return Optional.empty();
		}
		var message = new PushGateway.Message(notification.getId(), notification.getAlbumId(),
				notification.getTitle(), notification.getBody(), notification.getType().name(), notification.deepLink());
		return Optional.of(new Claim(id, device.getId(), device.getToken(), device.getTokenHash(),
				delivery.getAttemptCount(), message));
	}

	private boolean canDeliver(NotificationEntity notification, PushDeviceEntity device) {
		return device.isActive() && device.getUser().getId().equals(notification.getUser().getId())
				&& settings.findById(notification.getUser().getId())
						.map(configuration -> configuration.isPushEnabled() && configuration.allows(notification.getType()))
						.orElse(false);
	}

	@Transactional
	public void finish(Claim claim, PushGateway.Result result, Instant now) {
		var delivery = deliveries.findLockedById(claim.deliveryId()).orElseThrow();
		if (delivery.getCompletedAt() != null || delivery.getAttemptCount() != claim.attempt()) {
			return;
		}
		boolean retry = result == PushGateway.Result.RETRY;
		if (result == PushGateway.Result.TOKEN_UNREGISTERED) {
			retry = devices.deactivateToken(claim.deviceId(), claim.tokenHash(), now) == 0;
		}
		if (retry && claim.attempt() < MAX_ATTEMPTS) {
			delivery.retryAt(now.plus(Duration.ofMinutes(1L << (claim.attempt() - 1))));
		}
		else {
			delivery.complete(now);
		}
	}

	record Claim(long deliveryId, long deviceId, String token, String tokenHash, int attempt, PushGateway.Message message) {
	}
}
