package com.discpedia.config;

import com.discpedia.service.notification.PushGateway;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.AndroidNotification;
import com.google.firebase.messaging.ApnsConfig;
import com.google.firebase.messaging.Aps;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.Notification;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "app.notifications.fcm.enabled", havingValue = "true")
public class FirebaseMessagingConfig {

	@Bean(destroyMethod = "delete")
	FirebaseApp discpediaFirebaseApp(@Value("${app.notifications.fcm.project-id:}") String projectId) throws IOException {
		if (projectId.isBlank()) {
			throw new IllegalStateException("FIREBASE_PROJECT_ID is required when FCM_ENABLED=true");
		}
		var options = FirebaseOptions.builder().setProjectId(projectId.strip())
				.setCredentials(GoogleCredentials.getApplicationDefault())
				.setConnectTimeout(5_000).setReadTimeout(10_000).build();
		return FirebaseApp.initializeApp(options, "discpedia-fcm");
	}

	@Bean
	PushGateway firebasePushGateway(FirebaseApp app) {
		FirebaseMessaging messaging = FirebaseMessaging.getInstance(app);
		return (token, push) -> {
			String notificationKey = "discpedia-" + push.notificationId();
			var message = Message.builder().setToken(token)
					.setNotification(Notification.builder().setTitle(push.title()).setBody(push.body()).build())
					.setAndroidConfig(AndroidConfig.builder()
							.setPriority(AndroidConfig.Priority.HIGH)
							.setNotification(AndroidNotification.builder()
									.setChannelId("discpedia_default").setTag(notificationKey).build())
							.build())
					.setApnsConfig(ApnsConfig.builder().putHeader("apns-collapse-id", notificationKey)
							.setAps(Aps.builder().setSound("default").build()).build())
					.putData("notificationId", Long.toString(push.notificationId()))
					.putData("albumId", Long.toString(push.albumId()))
					.putData("type", push.type())
					.putData("deepLink", push.deepLink())
					.build();
			try {
				messaging.send(message);
				return PushGateway.Result.ACCEPTED;
			}
			catch (FirebaseMessagingException ex) {
				return classify(ex);
			}
		};
	}

	private static PushGateway.Result classify(FirebaseMessagingException ex) {
		if (ex.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) {
			return PushGateway.Result.TOKEN_UNREGISTERED;
		}
		return switch (ex.getErrorCode()) {
			case ABORTED, DEADLINE_EXCEEDED, INTERNAL, RESOURCE_EXHAUSTED, UNAVAILABLE, UNKNOWN -> PushGateway.Result.RETRY;
			default -> PushGateway.Result.REJECTED;
		};
	}
}
