package com.discpedia.controller.v1;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.entity.UserEntity;
import com.discpedia.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class V1PushDeviceTests {

	@Autowired
	private MockMvc mvc;
	@Autowired
	private UserRepository users;

	@Test
	void registersRotatesAndReleasesFcmTokenWithoutExposingIt() throws Exception {
		long owner = user("fcm-owner");
		long other = user("fcm-other");
		String installation = UUID.randomUUID().toString();
		String created = mvc.perform(register(owner, installation, "fixture-first-fcm-token", "FCM"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.active").value(true))
				.andExpect(jsonPath("$.data.token").doesNotExist())
				.andReturn().getResponse().getContentAsString();
		int deviceId = JsonPath.read(created, "$.data.deviceId");
		mvc.perform(register(owner, installation, "fixture-rotated-fcm-token", "FCM"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.deviceId").value(deviceId));
		mvc.perform(register(other, installation, "fixture-rotated-fcm-token", "FCM"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.data.errorCode").value("PUSH_TOKEN_ALREADY_REGISTERED"));
		mvc.perform(delete("/api/v1/me/push-devices/{id}", deviceId).with(jwt().jwt(j -> j.subject(Long.toString(other)))))
				.andExpect(status().isNotFound());
		for (int i = 0; i < 2; i++) {
			mvc.perform(delete("/api/v1/me/push-devices/{id}", deviceId).with(jwt().jwt(j -> j.subject(Long.toString(owner)))))
					.andExpect(status().isOk());
		}
		mvc.perform(register(other, installation, "fixture-rotated-fcm-token", "FCM"))
				.andExpect(status().isCreated());
	}

	@Test
	void validatesRegistrationAndRejectsNativeApnsTokens() throws Exception {
		long owner = user("fcm-input-validation");
		String installation = UUID.randomUUID().toString();
		mvc.perform(register(owner, installation, "not a token", "FCM"))
				.andExpect(status().isBadRequest());
		mvc.perform(register(owner, installation, "fixture-apns-token", "APNS"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.data.errorCode").value("UNSUPPORTED_PUSH_PLATFORM"));
	}

	private MockHttpServletRequestBuilder register(long user, String installation, String token, String platform) {
		return post("/api/v1/me/push-devices").with(jwt().jwt(j -> j.subject(Long.toString(user))))
				.contentType(MediaType.APPLICATION_JSON).content("""
						{"installationId":"%s","platform":"%s","token":"%s"}
						""".formatted(installation, platform, token));
	}

	private long user(String id) {
		return users.save(UserEntity.oauth("google", id, null, id, null)).getId();
	}
}
