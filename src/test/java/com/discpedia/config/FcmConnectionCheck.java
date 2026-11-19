package com.discpedia.config;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import java.io.IOException;

public final class FcmConnectionCheck {

	private FcmConnectionCheck() {
	}

	public static void main(String[] args) {
		String projectId = System.getenv("FIREBASE_PROJECT_ID");
		if (projectId == null || projectId.isBlank()) {
			throw new IllegalStateException("Set FIREBASE_PROJECT_ID before running this check.");
		}
		try {
			var app = new FirebaseMessagingConfig().discpediaFirebaseApp(projectId);
			try {
				validate(FirebaseMessaging.getInstance(app));
				System.out.println("FCM accepted the dry-run request for " + projectId.strip() + ".");
			}
			finally {
				app.delete();
			}
		}
		catch (IOException ex) {
			throw new IllegalStateException("Could not load Google Application Default Credentials.");
		}
		catch (FirebaseMessagingException ex) {
			throw new IllegalStateException("FCM dry-run failed: " + ex.getErrorCode() + " / " + ex.getMessagingErrorCode());
		}
	}

	static void validate(FirebaseMessaging messaging) throws FirebaseMessagingException {
		var message = Message.builder()
				.setTopic("discpedia-backend-validation")
				.setNotification(Notification.builder().setTitle("DiscPedia FCM validation").build())
				.build();
		messaging.send(message, true);
	}
}
