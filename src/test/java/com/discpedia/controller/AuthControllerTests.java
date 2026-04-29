package com.discpedia.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.dto.auth.AccessToken;
import com.discpedia.dto.auth.RefreshToken;
import com.discpedia.dto.auth.TokenPair;
import com.discpedia.dto.auth.TokenRefreshResult;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.InvalidRefreshTokenException;
import com.discpedia.service.auth.TokenService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({com.discpedia.config.JwtProperties.class, com.discpedia.config.RefreshTokenCookieFactory.class})
class AuthControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private TokenService tokenService;

	@Test
	void refreshRotatesCookieAndReturnsAccessToken() throws Exception {
		UserEntity user = UserEntity.oauth(
				"google",
				"google-sub-1",
				"user@example.com",
				"Google User",
				"https://example.com/google.png");
		when(tokenService.rotate("old-refresh-token"))
				.thenReturn(new TokenRefreshResult(
						new TokenPair(
								new AccessToken("new-access-token", "Bearer", 1800),
								new RefreshToken("new-refresh-token", 604800)),
						user));

		mockMvc.perform(post("/auth/refresh").cookie(new Cookie("refresh_token", "old-refresh-token")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken.token").value("new-access-token"))
				.andExpect(jsonPath("$.user.provider").value("google"))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("refresh_token=new-refresh-token")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("HttpOnly")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("SameSite=Strict")));
	}

	@Test
	void refreshRejectsMissingCookie() throws Exception {
		mockMvc.perform(post("/auth/refresh"))
				.andExpect(status().isUnauthorized())
				.andExpect(cookie().maxAge("refresh_token", 0));
	}

	@Test
	void refreshRejectsInvalidCookie() throws Exception {
		when(tokenService.rotate(anyString())).thenThrow(new InvalidRefreshTokenException());

		mockMvc.perform(post("/auth/refresh").cookie(new Cookie("refresh_token", "reused-token")))
				.andExpect(status().isUnauthorized())
				.andExpect(cookie().maxAge("refresh_token", 0));
	}

	@Test
	void logoutRevokesRefreshTokenAndClearsCookie() throws Exception {
		mockMvc.perform(post("/auth/logout").cookie(new Cookie("refresh_token", "refresh-token")))
				.andExpect(status().isNoContent())
				.andExpect(cookie().maxAge("refresh_token", 0));

		verify(tokenService).logout("refresh-token");
	}
}
