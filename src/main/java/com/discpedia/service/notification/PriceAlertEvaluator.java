package com.discpedia.service.notification;

import com.discpedia.dto.v1.P2ApiEnums.NotificationType;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.entity.NotificationEntity;
import com.discpedia.entity.PriceAlertEntity;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.repository.NotificationRepository;
import com.discpedia.repository.NotificationSettingsRepository;
import com.discpedia.repository.PriceAlertRepository;
import com.discpedia.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PriceAlertEvaluator {

	private final PriceAlertRepository alerts;
	private final MarketPriceSnapshotRepository snapshots;
	private final NotificationSettingsRepository settings;
	private final UserRepository users;
	private final NotificationRepository notifications;
	private final PushOutbox outbox;
	private final Clock clock;

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void evaluate(long albumId, LocalDate date) {
		var observed = snapshots.findByAladinItemIdAndSnapshotDate(albumId, date).orElse(null);
		if (observed == null || observed.getRepresentativePrice() == null) {
			return;
		}
		Integer previous = snapshots
				.findFirstByAladinItemIdAndSnapshotDateLessThanAndRepresentativePriceIsNotNullOrderBySnapshotDateDesc(albumId, date)
				.map(MarketPriceSnapshotEntity::getRepresentativePrice).orElse(null);
		var published = new ArrayList<NotificationEntity>();
		var now = clock.instant();
		for (var alert : alerts.findActiveForUpdate(albumId)) {
			if (observed.getFetchedAt().isBefore(alert.getUpdatedAt())) {
				continue;
			}
			var type = switch (alert.getCondition()) {
				case AT_OR_BELOW, AT_OR_ABOVE -> NotificationType.PRICE_TARGET_REACHED;
				case CHANGE_RATE_UP, CHANGE_RATE_DOWN -> NotificationType.PRICE_CHANGE;
			};
			var user = users.findLockedById(alert.getUser().getId()).orElseThrow();
			if (!settings.findById(user.getId()).map(value -> value.allows(type)).orElse(false)) {
				continue;
			}
			int current = observed.getRepresentativePrice();
			Boolean matched = matches(alert, current, previous);
			if (matched != null && alert.evaluate(date, matched, now)) {
				var notification = NotificationEntity.forPriceAlert(user, type, albumId,
						"중고 시세 알림", "「" + alert.getAlbumTitle() + "」 최저 등록가 " + current + "원",
						alert.getAlbumCoverUrl(), now, "price:" + alert.getId() + ":" + date);
				published.add(notifications.save(notification));
			}
		}
		outbox.enqueue(published, now);
	}

	private static Boolean matches(PriceAlertEntity alert, int current, Integer previous) {
		return switch (alert.getCondition()) {
			case AT_OR_BELOW -> current <= alert.getTargetPrice();
			case AT_OR_ABOVE -> current >= alert.getTargetPrice();
			case CHANGE_RATE_UP -> previous == null ? null : reachesRate(current - previous, previous, alert);
			case CHANGE_RATE_DOWN -> previous == null ? null : reachesRate(previous - current, previous, alert);
		};
	}

	private static boolean reachesRate(int difference, int previous, PriceAlertEntity alert) {
		var threshold = alert.getChangeRateThreshold().multiply(BigDecimal.valueOf(previous));
		return BigDecimal.valueOf(difference * 100L).compareTo(threshold) >= 0;
	}
}
