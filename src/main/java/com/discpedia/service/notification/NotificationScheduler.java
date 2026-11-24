package com.discpedia.service.notification;

import com.discpedia.service.catalog.Yes24NotificationCollector;
import java.time.Clock;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.notifications.scheduling-enabled", havingValue = "true", matchIfMissing = true)
public class NotificationScheduler {

	private final Optional<Yes24NotificationCollector> collector;
	private final NotificationQueue queue;
	private final Clock clock;

	@Scheduled(cron = "0 0 3 * * *", zone = "Asia/Seoul")
	public void collect() {
		collector.ifPresent(Yes24NotificationCollector::collect);
	}

	@Scheduled(cron = "0 * * * * *", zone = "Asia/Seoul")
	public void publishDue() {
		int published = queue.publishDue(clock.instant());
		if (published > 0) {
			log.info("notifications_published count={}", published);
		}
	}
}
