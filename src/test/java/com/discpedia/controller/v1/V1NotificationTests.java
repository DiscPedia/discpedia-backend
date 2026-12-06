package com.discpedia.controller.v1;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.entity.ReviewEntity;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.service.v1.V1ReviewService;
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

	@Autowired
	private ReviewRepository reviews;
	@Autowired
	private V1ReviewService reviewService;

	@Test
	void publishesOnlyTheFirstLikePerReviewerAndRespectsPreferences() throws Exception {
		long owner = Long.parseLong(user("like-owner"));
		long fan = Long.parseLong(user("like-fan"));
		long mutedFan = Long.parseLong(user("like-muted-fan"));
		long review = reviews.save(ReviewEntity.create(users.findById(owner).orElseThrow(), 27L,
				"음반 제목", "가수", null, 4, "리뷰")).getId();
		var author = jwt().jwt(j -> j.subject(Long.toString(owner)));
		mvc.perform(get("/api/v1/me/notification-settings").with(author))
				.andExpect(jsonPath("$.data.reviewLikeEnabled").value(true));
		reviewService.like(owner, review);
		reviewService.like(fan, review);
		reviewService.like(fan, review);
		reviewService.unlike(fan, review);
		reviewService.like(fan, review);
		mvc.perform(patch("/api/v1/me/notification-settings").with(author)
						.contentType(MediaType.APPLICATION_JSON).content("{\"reviewLikeEnabled\":false}"))
				.andExpect(jsonPath("$.data.reviewLikeEnabled").value(false));
		reviewService.like(mutedFan, review);
		reviewService.unlike(mutedFan, review);
		mvc.perform(patch("/api/v1/me/notification-settings").with(author)
						.contentType(MediaType.APPLICATION_JSON).content("{\"reviewLikeEnabled\":true}"))
				.andExpect(jsonPath("$.data.reviewLikeEnabled").value(true));
		reviewService.like(mutedFan, review);
		mvc.perform(get("/api/v1/notifications").param("type", "REVIEW_LIKE").with(author))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.unreadCount").value(1))
				.andExpect(jsonPath("$.data.totalItems").value(1))
				.andExpect(jsonPath("$.data.items[0].title").value("like-fan님이 내 리뷰에 좋아요를 눌렀어요"))
				.andExpect(jsonPath("$.data.items[0].body").value("음반 제목"))
				.andExpect(jsonPath("$.data.items[0].action.deepLink").value("discpedia://albums/27?reviewId=" + review));
		reviewService.delete(owner, review);
	}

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
