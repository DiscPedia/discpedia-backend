package com.discpedia.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.discpedia.service.notification.PushGateway;
import com.google.api.client.testing.http.MockHttpTransport;
import com.google.api.client.testing.http.MockLowLevelHttpResponse;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FirebaseMessagingConfigTests {

	@Test
	void usesTheFcmHttpV1EndpointAndSendsTheNotificationWithItsDeepLink() throws Exception {
		var transport = transport(200, "{\"name\":\"projects/fixture-project/messages/123\"}");
		var app = app(transport);
		try {
			var gateway = new FirebaseMessagingConfig().firebasePushGateway(app);
			var result = gateway.send("fixture-fcm-token", message());
			assertThat(result).isEqualTo(PushGateway.Result.ACCEPTED);

			var request = transport.getLowLevelHttpRequest();
			assertThat(request.getUrl()).isEqualTo("https://fcm.googleapis.com/v1/projects/fixture-project/messages:send");
			assertThat(request.getFirstHeaderValue("Authorization")).isEqualTo("Bearer fixture-access-token");
			var payload = JsonPath.parse(request.getContentAsString());
			assertThat(payload.<String>read("$.message.token")).isEqualTo("fixture-fcm-token");
			assertThat(payload.<String>read("$.message.notification.title")).isEqualTo("신보 알림");
			assertThat(payload.<String>read("$.message.data.deepLink")).isEqualTo("discpedia://albums/1000000000042");
			assertThat(payload.<String>read("$.message.android.notification.tag")).isEqualTo("discpedia-12");
			assertThat(payload.<String>read("$.message.android.priority")).isEqualTo("high");
			assertThat(payload.<String>read("$.message.android.notification.channel_id")).isEqualTo("discpedia_default");
			assertThat(payload.<String>read("$.message.apns.headers['apns-collapse-id']")).isEqualTo("discpedia-12");
		}
		finally {
			app.delete();
		}
	}

	@Test
	void distinguishesAnUnregisteredTokenFromAnOrdinaryNotFoundResponse() {
		var transport = transport(404, """
				{"error":{"code":404,"status":"NOT_FOUND","message":"Unregistered",
				"details":[{"@type":"type.googleapis.com/google.firebase.fcm.v1.FcmError","errorCode":"UNREGISTERED"}]}}
				""");
		var app = app(transport);
		try {
			var gateway = new FirebaseMessagingConfig().firebasePushGateway(app);
			assertThat(gateway.send("fixture-fcm-token", message())).isEqualTo(PushGateway.Result.TOKEN_UNREGISTERED);
		}
		finally {
			app.delete();
		}
	}

	@Test
	void validatesServerCredentialsWithoutDeliveringAMessageOrUsingADeviceToken() throws Exception {
		var transport = transport(200, "{\"name\":\"projects/fixture-project/messages/123\"}");
		var app = app(transport);
		try {
			FcmConnectionCheck.validate(FirebaseMessaging.getInstance(app));

			var request = transport.getLowLevelHttpRequest();
			var payload = JsonPath.parse(request.getContentAsString());
			assertThat(request.getUrl()).isEqualTo("https://fcm.googleapis.com/v1/projects/fixture-project/messages:send");
			assertThat(payload.<Boolean>read("$.validate_only")).isTrue();
			assertThat(payload.<String>read("$.message.topic")).isEqualTo("discpedia-backend-validation");
		}
		finally {
			app.delete();
		}
	}

	private static PushGateway.Message message() {
		return new PushGateway.Message(12, 1_000_000_000_042L, "신보 알림", "새 음반이 등록됐어요", "ARTIST_NEW_RELEASE",
				"discpedia://albums/1000000000042");
	}

	private static MockHttpTransport transport(int statusCode, String body) {
		return new MockHttpTransport.Builder().setLowLevelHttpResponse(new MockLowLevelHttpResponse()
				.setStatusCode(statusCode).setContentType("application/json; charset=UTF-8").setContent(body)).build();
	}

	private static FirebaseApp app(MockHttpTransport transport) {
		var credentials = GoogleCredentials.create(new AccessToken("fixture-access-token", Date.from(Instant.now().plusSeconds(3600))));
		var options = FirebaseOptions.builder().setCredentials(credentials).setProjectId("fixture-project")
				.setHttpTransport(transport).build();
		return FirebaseApp.initializeApp(options, "firebase-test-" + UUID.randomUUID());
	}
}
