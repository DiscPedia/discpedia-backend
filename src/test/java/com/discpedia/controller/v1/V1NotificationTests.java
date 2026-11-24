package com.discpedia.controller.v1;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.entity.UserEntity;
import com.discpedia.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class V1NotificationTests {

	@Autowired
	private MockMvc mvc;
	@Autowired
	private UserRepository users;

	@Test
	void readsAndUpdatesOnlyTheCurrentUsersSettings() throws Exception {
		String owner = user("notification-settings-owner");
		String other = user("notification-settings-other");

		mvc.perform(get("/api/v1/me/notification-settings").with(jwt().jwt(j -> j.subject(owner))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.preorderReminderEnabled").value(true));
		mvc.perform(patch("/api/v1/me/notification-settings").with(jwt().jwt(j -> j.subject(owner)))
						.contentType(MediaType.APPLICATION_JSON).content("{\"preorderReminderEnabled\":false}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.preorderReminderEnabled").value(false))
				.andExpect(jsonPath("$.data.artistNewReleaseEnabled").value(true))
				.andExpect(jsonPath("$.data.updatedAt").isString());
		mvc.perform(get("/api/v1/me/notification-settings").with(jwt().jwt(j -> j.subject(other))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.preorderReminderEnabled").value(true));
	}

	@Test
	void exposesEmptyInboxAndRequiresAuthentication() throws Exception {
		String user = user("notification-empty-inbox");
		mvc.perform(get("/api/v1/notifications")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/v1/notifications").with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items").isEmpty())
				.andExpect(jsonPath("$.data.unreadCount").value(0));
		mvc.perform(put("/api/v1/notifications/999999/read").with(jwt().jwt(j -> j.subject(user))))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.data.errorCode").value("NOTIFICATION_NOT_FOUND"));
	}

	private String user(String providerId) {
		return users.save(UserEntity.oauth("google", providerId, null, providerId, null)).getId().toString();
	}
}
