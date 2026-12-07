package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.dto.auth.OAuthLoginResult;
import com.discpedia.dto.auth.TokenPair;
import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.RefreshTokenRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.auth.OAuthLoginService;
import com.discpedia.service.auth.TokenService;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class V1AccountDeletionTests {

	@Autowired
	private MockMvc mvc;
	@Autowired
	private UserRepository users;
	@Autowired
	private ReviewRepository reviews;
	@Autowired
	private CollectionItemRepository collectionItems;
	@Autowired
	private RefreshTokenRepository refreshTokens;
	@Autowired
	private TokenService tokenService;
	@Autowired
	private OAuthLoginService oauthLoginService;

	@Test
	void deletesAccountClearsRefreshCookieAndInvalidatesRefreshTokens() throws Exception {
		UserEntity user = users.save(UserEntity.oauth("kakao", "account-deletion-user", null, "탈퇴 사용자", null));
		user.completeOnboarding();
		user = users.save(user);
		long userId = user.getId();
		reviews.save(ReviewEntity.create(user, 100L, "Album", "Artist", null, 4.0, "리뷰"));
		collectionItems.save(CollectionItemEntity.create(user, 100L, "Album", "Artist", null, MediaType.CD, null, null,
				20_000, 18_000, CollectionStatus.OWNED, AlbumCondition.NEW, 18_000, null, null, null));
		TokenPair tokens = tokenService.issue(user);

		mvc.perform(delete("/api/v1/me").with(jwt().jwt(j -> j.subject(Long.toString(userId))))
						.cookie(new Cookie("refresh_token", tokens.refreshToken().token())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value("Account deleted"))
				.andExpect(jsonPath("$.data").doesNotExist())
				.andExpect(jsonPath("$.timestamp").exists())
				.andExpect(content().string(containsString("\"data\":null")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refresh_token=")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")));

		assertThat(users.findById(userId)).isEmpty();
		assertThat(users.findByProviderAndProviderId("kakao", "account-deletion-user")).isEmpty();
		assertThat(reviews.countByUserId(userId)).isZero();
		assertThat(collectionItems.countByUserId(userId)).isZero();
		assertThat(refreshTokens.findAll()).noneMatch(token -> token.getUser().getId() == userId);

		mvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", tokens.refreshToken().token())))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.data.errorCode").value("INVALID_REFRESH_TOKEN"));
		mvc.perform(get("/api/v1/me").with(jwt().jwt(j -> j.subject(Long.toString(userId)))))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.data.errorCode").value("USER_NOT_FOUND"));
		mvc.perform(delete("/api/v1/me").with(jwt().jwt(j -> j.subject(Long.toString(userId)))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Account deleted"));

		OAuthLoginResult rejoined = oauthLoginService.login("kakao", new DefaultOAuth2User(
				List.of(new SimpleGrantedAuthority("ROLE_USER")),
				Map.of("id", "account-deletion-user", "kakao_account", Map.of("profile", Map.of("nickname", "탈퇴 사용자"))),
				"id"));
		assertThat(rejoined.user().getId()).isNotEqualTo(userId);
		assertThat(rejoined.user().isOnboardingCompleted()).isFalse();
		assertThat(reviews.countByUserId(rejoined.user().getId())).isZero();
	}

	@Test
	void rejectsAnonymousAccountDeletion() throws Exception {
		mvc.perform(delete("/api/v1/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("UNAUTHORIZED"));
	}
}
