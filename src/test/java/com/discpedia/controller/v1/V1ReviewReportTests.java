package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.entity.ReviewEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.ReviewReportRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.catalog.CatalogAlbum;
import com.discpedia.service.catalog.CatalogClient;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class V1ReviewReportTests {

	@Autowired
	private MockMvc mvc;
	@Autowired
	private ObjectMapper objectMapper;
	@Autowired
	private UserRepository users;
	@Autowired
	private ReviewRepository reviews;
	@Autowired
	private ReviewReportRepository reports;
	@MockitoBean
	private CatalogClient catalog;

	@Test
	void reportsReviewAndHidesItFromReporterOnly() throws Exception {
		long albumId = 810_000_001L;
		UserEntity author = user("success-author");
		UserEntity reporter = user("success-reporter");
		UserEntity bystander = user("success-bystander");
		ReviewEntity review = reviews.save(review(author, albumId));

		long reportId = readLong(report(reporter, review.getId(), """
				{"reason": "SPAM", "detail": "  광고 링크가 반복해서 올라옵니다.  "}
				""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value("Review reported"))
				.andExpect(jsonPath("$.data.reportId").isNumber())
				.andExpect(jsonPath("$.data.hidden").value(false))
				.andExpect(jsonPath("$.timestamp").exists()), "/data/reportId");

		assertThat(reports.findById(reportId).orElseThrow().getDetail()).isEqualTo("광고 링크가 반복해서 올라옵니다.");

		mvc.perform(get("/api/v1/albums/{albumId}/reviews", albumId).with(jwtFor(reporter)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items.length()").value(0))
				.andExpect(jsonPath("$.data.totalItems").value(0));
		mvc.perform(get("/api/v1/albums/{albumId}/reviews", albumId).with(jwtFor(bystander)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].reviewId").value(review.getId()))
				.andExpect(jsonPath("$.data.totalItems").value(1));
		mvc.perform(get("/api/v1/albums/{albumId}/reviews", albumId).with(jwtFor(author)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].reviewId").value(review.getId()));
	}

	@Test
	void duplicateReportIsIdempotent() throws Exception {
		UserEntity author = user("dup-author");
		UserEntity reporter = user("dup-reporter");
		ReviewEntity review = reviews.save(review(author, 810_000_002L));

		long first = readLong(report(reporter, review.getId(), "{\"reason\": \"ABUSE\"}")
				.andExpect(status().isOk()), "/data/reportId");
		report(reporter, review.getId(), "{\"reason\": \"OTHER\", \"detail\": null}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.reportId").value(first))
				.andExpect(jsonPath("$.data.hidden").value(false));

		assertThat(reports.countByReviewId(review.getId())).isEqualTo(1);
	}

	@Test
	void rejectsReportingOwnReview() throws Exception {
		UserEntity author = user("own-author");
		ReviewEntity review = reviews.save(review(author, 810_000_003L));

		report(author, review.getId(), "{\"reason\": \"SPAM\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Cannot report own review"))
				.andExpect(jsonPath("$.data.status").value(400))
				.andExpect(jsonPath("$.data.errorCode").value("CANNOT_REPORT_OWN_REVIEW"));
	}

	@Test
	void returnsNotFoundForMissingReview() throws Exception {
		UserEntity reporter = user("missing-reporter");

		report(reporter, 987_654_321L, "{\"reason\": \"SPAM\"}")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Review not found"))
				.andExpect(jsonPath("$.data.errorCode").value("REVIEW_NOT_FOUND"));
	}

	@Test
	void rejectsInvalidReasonMissingReasonAndTooLongDetail() throws Exception {
		UserEntity author = user("validation-author");
		UserEntity reporter = user("validation-reporter");
		ReviewEntity review = reviews.save(review(author, 810_000_004L));

		report(reporter, review.getId(), "{\"reason\": \"RUDE\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Validation failed"))
				.andExpect(jsonPath("$.data.errorCode").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.data.fieldErrors.reason").exists());
		report(reporter, review.getId(), "{\"detail\": \"사유 없음\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.data.errorCode").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.data.fieldErrors.reason").exists());
		report(reporter, review.getId(), "{\"reason\": \"OTHER\", \"detail\": \"%s\"}".formatted("가".repeat(501)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.data.errorCode").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.data.fieldErrors.detail").exists());
		report(reporter, review.getId(), "{\"reason\": \"OTHER\", \"detail\": \"  %s  \"}".formatted("가".repeat(500)))
				.andExpect(status().isOk());

		assertThat(reports.countByReviewId(review.getId())).isEqualTo(1);
	}

	@Test
	void rejectsAnonymousReport() throws Exception {
		mvc.perform(post("/api/v1/reviews/{reviewId}/reports", 1L)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"reason\": \"SPAM\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("UNAUTHORIZED"));
	}

	@Test
	void threeDistinctReportersHideReviewFromEveryoneButAuthorStillSeesItInMyReviews() throws Exception {
		long albumId = 810_000_005L;
		UserEntity author = user("hidden-author");
		UserEntity bystander = user("hidden-bystander");
		ReviewEntity review = reviews.save(review(author, albumId));
		ReviewEntity untouched = reviews.save(review(bystander, albumId));

		report(user("hidden-1"), review.getId(), "{\"reason\": \"SPAM\"}")
				.andExpect(jsonPath("$.data.hidden").value(false));
		report(user("hidden-2"), review.getId(), "{\"reason\": \"ABUSE\"}")
				.andExpect(jsonPath("$.data.hidden").value(false));
		mvc.perform(get("/api/v1/albums/{albumId}/reviews", albumId).with(jwtFor(bystander)))
				.andExpect(jsonPath("$.data.totalItems").value(2));

		report(user("hidden-3"), review.getId(), "{\"reason\": \"SEXUAL\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.hidden").value(true));

		mvc.perform(get("/api/v1/albums/{albumId}/reviews", albumId).with(jwtFor(bystander)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(1))
				.andExpect(jsonPath("$.data.items[0].reviewId").value(untouched.getId()));
		mvc.perform(get("/api/v1/albums/{albumId}/reviews", albumId).with(jwtFor(author)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(1))
				.andExpect(jsonPath("$.data.items[0].reviewId").value(untouched.getId()));
		mvc.perform(get("/api/v1/me/reviews").with(jwtFor(author)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].reviewId").value(review.getId()));
	}

	@Test
	void authorSeesHiddenFlagAndCanDeleteAndRewriteHiddenReview() throws Exception {
		long albumId = 810_000_009L;
		when(catalog.findAlbum(albumId)).thenReturn(Optional.of(album(albumId)));
		UserEntity author = user("rewrite-author");
		UserEntity bystander = user("rewrite-bystander");

		long reviewId = readLong(mvc.perform(post("/api/v1/albums/{albumId}/reviews", albumId)
						.with(jwtFor(author))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"rating\": 4.0, \"content\": \"처음 쓴 리뷰\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.hidden").value(false)), "/data/reviewId");
		mvc.perform(get("/api/v1/me/reviews").with(jwtFor(author)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].reviewId").value(reviewId))
				.andExpect(jsonPath("$.data.items[0].hidden").value(false));

		report(user("rewrite-1"), reviewId, "{\"reason\": \"SPAM\"}").andExpect(status().isOk());
		report(user("rewrite-2"), reviewId, "{\"reason\": \"ABUSE\"}").andExpect(status().isOk());
		mvc.perform(get("/api/v1/me/reviews").with(jwtFor(author)))
				.andExpect(jsonPath("$.data.items[0].hidden").value(false));
		report(user("rewrite-3"), reviewId, "{\"reason\": \"OTHER\"}")
				.andExpect(jsonPath("$.data.hidden").value(true));

		mvc.perform(get("/api/v1/me/reviews").with(jwtFor(author)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].reviewId").value(reviewId))
				.andExpect(jsonPath("$.data.items[0].album.albumId").value(albumId))
				.andExpect(jsonPath("$.data.items[0].rating").value(4.0))
				.andExpect(jsonPath("$.data.items[0].content").value("처음 쓴 리뷰"))
				.andExpect(jsonPath("$.data.items[0].createdAt").exists())
				.andExpect(jsonPath("$.data.items[0].hidden").value(true));
		mvc.perform(patch("/api/v1/reviews/{reviewId}", reviewId)
						.with(jwtFor(author))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"rating\": 3.5, \"content\": \"수정한 리뷰\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.hidden").value(true));
		mvc.perform(get("/api/v1/albums/{albumId}/reviews", albumId).with(jwtFor(bystander)))
				.andExpect(jsonPath("$.data.totalItems").value(0));

		mvc.perform(delete("/api/v1/reviews/{reviewId}", reviewId).with(jwtFor(author)))
				.andExpect(status().isOk());
		assertThat(reports.countByReviewId(reviewId)).isZero();

		long newReviewId = readLong(mvc.perform(post("/api/v1/albums/{albumId}/reviews", albumId)
						.with(jwtFor(author))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"rating\": 5.0, \"content\": \"다시 쓴 리뷰\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.hidden").value(false)), "/data/reviewId");
		assertThat(newReviewId).isNotEqualTo(reviewId);
		assertThat(reports.countByReviewId(newReviewId)).isZero();
		mvc.perform(get("/api/v1/me/reviews").with(jwtFor(author)))
				.andExpect(jsonPath("$.data.totalItems").value(1))
				.andExpect(jsonPath("$.data.items[0].reviewId").value(newReviewId))
				.andExpect(jsonPath("$.data.items[0].hidden").value(false));
		mvc.perform(get("/api/v1/albums/{albumId}/reviews", albumId).with(jwtFor(bystander)))
				.andExpect(jsonPath("$.data.totalItems").value(1))
				.andExpect(jsonPath("$.data.items[0].reviewId").value(newReviewId));
	}

	@Test
	void deletingReviewAlsoDeletesItsReports() throws Exception {
		UserEntity author = user("delete-author");
		UserEntity reporter = user("delete-reporter");
		ReviewEntity review = reviews.save(review(author, 810_000_006L));
		report(reporter, review.getId(), "{\"reason\": \"PERSONAL_INFO\"}").andExpect(status().isOk());

		mvc.perform(delete("/api/v1/reviews/{reviewId}", review.getId()).with(jwtFor(author)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Review deleted"));

		assertThat(reviews.findById(review.getId())).isEmpty();
		assertThat(reports.countByReviewId(review.getId())).isZero();
	}

	@Test
	void accountDeletionSucceedsWithReportsByAndOnTheUser() throws Exception {
		UserEntity leaving = user("account-leaving");
		UserEntity other = user("account-other");
		UserEntity third = user("account-third");
		ReviewEntity leavingReview = reviews.save(review(leaving, 810_000_007L));
		ReviewEntity otherReview = reviews.save(review(other, 810_000_008L));
		report(other, leavingReview.getId(), "{\"reason\": \"SPAM\"}").andExpect(status().isOk());
		report(leaving, otherReview.getId(), "{\"reason\": \"ABUSE\"}").andExpect(status().isOk());
		long thirdReportId = readLong(report(third, otherReview.getId(), "{\"reason\": \"OTHER\"}")
				.andExpect(status().isOk()), "/data/reportId");

		mvc.perform(delete("/api/v1/me").with(jwtFor(leaving)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Account deleted"));

		assertThat(users.findById(leaving.getId())).isEmpty();
		assertThat(reviews.findById(leavingReview.getId())).isEmpty();
		assertThat(reports.countByReviewId(leavingReview.getId())).isZero();
		assertThat(reports.countByReviewId(otherReview.getId())).isEqualTo(1);
		assertThat(reports.findById(thirdReportId)).isPresent();
	}

	private ResultActions report(UserEntity reporter, long reviewId, String body) throws Exception {
		return mvc.perform(post("/api/v1/reviews/{reviewId}/reports", reviewId)
				.with(jwtFor(reporter))
				.contentType(MediaType.APPLICATION_JSON)
				.content(body));
	}

	private long readLong(ResultActions actions, String pointer) throws Exception {
		return objectMapper.readTree(actions.andReturn().getResponse().getContentAsString()).at(pointer).asLong();
	}

	private UserEntity user(String providerId) {
		return users.save(UserEntity.oauth("kakao", "review-report-" + providerId, null, providerId, null));
	}

	private static ReviewEntity review(UserEntity user, long albumId) {
		return ReviewEntity.create(user, albumId, "Album " + albumId, "Artist", null, 4.0, "리뷰 내용");
	}

	private static CatalogAlbum album(long albumId) {
		return new CatalogAlbum(albumId, "Album " + albumId, "Artist", com.discpedia.dto.v1.ApiEnums.MediaType.CD,
				"2026-01-01", null, null, null, null, null, 20_000, 22_000, null, null, null, null, null, 0, 0, false,
				true, 0, null);
	}

	private static JwtRequestPostProcessor jwtFor(UserEntity user) {
		return jwt().jwt(jwt -> jwt.subject(user.getId().toString()));
	}
}
