package com.discpedia.service.notification;

import java.time.Clock;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class FcmPushDispatcher {

	private final Optional<PushGateway> gateway;
	private final PushOutbox outbox;
	private final Clock clock;

	public void dispatch() {
		gateway.ifPresent(this::dispatch);
	}

	private void dispatch(PushGateway sender) {
		for (long id : outbox.dueIds(clock.instant())) {
			outbox.claim(id, clock.instant()).ifPresent(claim -> send(sender, claim));
		}
	}

	private void send(PushGateway sender, PushOutbox.Claim claim) {
		PushGateway.Result result;
		try {
			result = sender.send(claim.token(), claim.message());
		}
		catch (RuntimeException ex) {
			result = PushGateway.Result.RETRY;
		}
		if (result == PushGateway.Result.ACCEPTED) {
			log.info("fcm_delivery_accepted deliveryId={} notificationId={} deviceId={} attempt={}",
					claim.deliveryId(), claim.message().notificationId(), claim.deviceId(), claim.attempt());
		}
		else {
			log.warn("fcm_delivery_failed deliveryId={} attempt={} result={}", claim.deliveryId(), claim.attempt(), result);
		}
		outbox.finish(claim, result, clock.instant());
	}
}
