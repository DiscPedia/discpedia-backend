package com.discpedia.service.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.discpedia.dto.v1.P2ApiEnums.NotificationType;
import com.discpedia.dto.v1.P2ApiEnums.PushPlatform;
import com.discpedia.dto.v1.V1NotificationDtos.RegisterPushDeviceRequest;
import com.discpedia.dto.v1.V1NotificationDtos.UpdateNotificationSettingsRequest;
import com.discpedia.entity.NotificationEntity;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.service.v1.V1ReviewService;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.NotificationRepository;
import com.discpedia.repository.PushDeviceRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.v1.V1NotificationService;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:fcm-push;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
class FcmPushIntegrationTests {

	private static final Instant NINE_KST = Instant.parse("2026-11-20T00:00:00Z");
	private static final long ALBUM_ID = 1_000_201_048_079L;

	@Autowired
	private NotificationQueue notifications;
	@Autowired
	private NotificationRepository inbox;
	@Autowired
	private UserRepository users;
	@Autowired
	private PushDeviceService registration;
	@Autowired
	private PushDeviceRepository devices;
	@Autowired
	private V1NotificationService settings;
	@Autowired
	private FcmPushDispatcher dispatcher;
	@Autowired
	private ReviewRepository reviews;
	@Autowired
	private V1ReviewService reviewService;
	@MockitoBean
	private PushGateway gateway;
	@MockitoBean(name = "portfolioClock")
	private Clock clock;

	@Test
	void dispatchesPublishedNotificationsOnceToOptedInFcmDevices() {
		var optedIn = user("push-opted-in");
		var optedOut = user("push-opted-out");
		when(clock.instant()).thenReturn(NINE_KST.minusSeconds(1));
		register(optedIn, "fixture-active-device");
		register(optedOut, "fixture-opted-out-device");
		pushEnabled(optedIn, true);
		var alert = schedule(optedIn, NotificationType.ARTIST_NEW_RELEASE);
		schedule(optedOut, NotificationType.PREORDER_REMINDER);

		assertThat(notifications.publishDue(clock.instant())).isZero();
		dispatcher.dispatch();
		verifyNoInteractions(gateway);

		when(clock.instant()).thenReturn(NINE_KST);
		when(gateway.send(eq("fixture-active-device"), any())).thenReturn(PushGateway.Result.ACCEPTED);
		assertThat(notifications.publishDue(clock.instant())).isEqualTo(2);
		dispatcher.dispatch();
		assertThat(notifications.publishDue(clock.instant())).isZero();
		dispatcher.dispatch();
		var message = ArgumentCaptor.forClass(PushGateway.Message.class);
		verify(gateway).send(eq("fixture-active-device"), message.capture());
		verifyNoMoreInteractions(gateway);
		assertThat(message.getValue().notificationId()).isEqualTo(alert.getId());
		assertThat(message.getValue().albumId()).isEqualTo(ALBUM_ID);
		assertThat(message.getValue().type()).isEqualTo("ARTIST_NEW_RELEASE");
		assertThat(settings.unreadCount(optedOut.getId()).unreadCount()).isEqualTo(1);
	}

	@Test
	void retriesTransientFailureAndDeactivatesTheUnregisteredToken() {
		var user = user("push-retry");
		when(clock.instant()).thenReturn(NINE_KST);
		long deviceId = register(user, "fixture-expired-on-retry");
		pushEnabled(user, true);
		schedule(user, NotificationType.PREORDER_REMINDER);
		notifications.publishDue(clock.instant());
		when(gateway.send(eq("fixture-expired-on-retry"), any()))
				.thenReturn(PushGateway.Result.RETRY, PushGateway.Result.TOKEN_UNREGISTERED);

		dispatcher.dispatch();
		assertThat(devices.findById(deviceId).orElseThrow().isActive()).isTrue();
		when(clock.instant()).thenReturn(NINE_KST.plusSeconds(59));
		dispatcher.dispatch();
		verify(gateway).send(eq("fixture-expired-on-retry"), any());
		when(clock.instant()).thenReturn(NINE_KST.plusSeconds(60));
		dispatcher.dispatch();
		assertThat(devices.findById(deviceId).orElseThrow().isActive()).isFalse();
		assertThat(devices.findById(deviceId).orElseThrow().getToken()).isNull();
		assertThat(settings.unreadCount(user.getId()).unreadCount()).isEqualTo(1);
		dispatcher.dispatch();
		verify(gateway, times(2)).send(eq("fixture-expired-on-retry"), any());
	}

	@Test
	void checksPushConsentAgainBeforeSending(CapturedOutput output) {
		var user = user("push-revoked");
		when(clock.instant()).thenReturn(NINE_KST);
		register(user, "fixture-revoked-device");
		pushEnabled(user, true);
		schedule(user, NotificationType.ARTIST_NEW_RELEASE);
		notifications.publishDue(clock.instant());
		pushEnabled(user, false);
		dispatcher.dispatch();
		assertThat(output).contains("fcm_delivery_skipped", "reason=device_or_settings_ineligible");
		verifyNoInteractions(gateway);
		assertThat(settings.unreadCount(user.getId()).unreadCount()).isEqualTo(1);
	}

	@Test
	void sendsOnePushWithTheLikedReviewLink(CapturedOutput output) {
		when(clock.instant()).thenReturn(NINE_KST);
		var owner = user("review-push-owner");
		var actor = user("review-push-fan");
		register(owner, "review-device");
		pushEnabled(owner, true);
		var review = reviews.save(ReviewEntity.create(owner, ALBUM_ID, "음반", "가수", null, 4, "좋아요"));
		when(gateway.send(eq("review-device"), any())).thenReturn(PushGateway.Result.ACCEPTED);
		reviewService.like(actor.getId(), review.getId());
		reviewService.unlike(actor.getId(), review.getId());
		reviewService.like(actor.getId(), review.getId());
		dispatcher.dispatch();

		var message = ArgumentCaptor.forClass(PushGateway.Message.class);
		verify(gateway).send(eq("review-device"), message.capture());
		assertThat(message.getValue().deepLink()).isEqualTo("discpedia://albums/" + ALBUM_ID + "?reviewId=" + review.getId());
		assertThat(message.getValue().type()).isEqualTo("REVIEW_LIKE");
		assertThat(output).contains("fcm_delivery_accepted", "notificationId=" + message.getValue().notificationId());
		verifyNoMoreInteractions(gateway);
	}

	private NotificationEntity schedule(UserEntity user, NotificationType type) {
		return inbox.save(NotificationEntity.schedule(user, type, ALBUM_ID, "New album", "An album is ready", null, NINE_KST));
	}

	private UserEntity user(String id) {
		return users.save(UserEntity.oauth("google", id, null, id, null));
	}

	private long register(UserEntity user, String token) {
		return registration.register(user.getId(), new RegisterPushDeviceRequest(UUID.randomUUID(), PushPlatform.FCM, token, null))
				.device().deviceId();
	}

	private void pushEnabled(UserEntity user, boolean enabled) {
		settings.updateSettings(user.getId(), new UpdateNotificationSettingsRequest(null, enabled, null, null, null, null));
	}
}
