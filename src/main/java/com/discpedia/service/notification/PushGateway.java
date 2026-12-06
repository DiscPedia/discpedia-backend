package com.discpedia.service.notification;

public interface PushGateway {

	Result send(String token, Message message);

	record Message(long notificationId, long albumId, String title, String body, String type, String deepLink) {
	}

	enum Result {
		ACCEPTED, TOKEN_UNREGISTERED, RETRY, REJECTED
	}
}
