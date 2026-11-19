package com.discpedia.service.notification;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = {"app.notifications.scheduling-enabled", "app.notifications.fcm.enabled"}, havingValue = "true")
class FcmPushScheduler {

	private final FcmPushDispatcher dispatcher;

	@Scheduled(cron = "5,35 * * * * *", zone = "Asia/Seoul")
	void dispatch() {
		dispatcher.dispatch();
	}
}
