package com.discpedia.controller.v1;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.config.JwtProperties;
import com.discpedia.config.RefreshTokenCookieFactory;
import com.discpedia.dto.auth.AccessToken;
import com.discpedia.dto.auth.OAuthLoginResult;
import com.discpedia.dto.auth.RefreshToken;
import com.discpedia.dto.auth.TokenPair;
import com.discpedia.dto.auth.TokenRefreshResult;
import com.discpedia.dto.auth.V1OAuthAuthorizeResult;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.InvalidRefreshTokenException;
import com.discpedia.service.auth.TokenService;
import com.discpedia.service.auth.V1OAuthAuthorizationService;
import com.discpedia.service.auth.V1OAuthLoginApiService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(V1AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({JwtProperties.class, RefreshTokenCookieFactory.class})
class V1AuthControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private V1OAuthAuthorizationService authorizationService;

	@MockitoBean
	private V1OAuthLoginApiService oauthLoginApiService;

	@MockitoBean
	private TokenService tokenService;

	@Test
	void authorizeReturnsProviderAuthorizationUrlAndState() throws Exception {
		when(authorizationService.authorize(eq("kakao"), any(HttpServletRequest.class)))
				.thenReturn(new V1OAuthAuthorizeResult(
						"kakao",
						"https://kauth.kakao.com/oauth/authorize?client_id=test&state=signed-state",
						"signed-state",
						"http://localhost/login/oauth2/code/kakao"));

		mockMvc.perform(get("/api/v1/auth/oauth/kakao/authorize"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.provider").value("kakao"))
				.andExpect(jsonPath("$.data.authorizationUrl").value("https://kauth.kakao.com/oauth/authorize?client_id=test&state=signed-state"))
				.andExpect(jsonPath("$.data.state").value("signed-state"));
	}

	@Test
	void oauthLoginReturnsAccessTokenAndRefreshCookie() throws Exception {
		UserEntity user = UserEntity.oauth(
				"kakao",
				"12345",
				"user@example.com",
				"준서초이",
				"https://example.com/profile.png");
		ReflectionTestUtils.setField(user, "id", 7L);
		when(oauthLoginApiService.login(eq("kakao"), eq("authorization-code"), eq("signed-state"), any(HttpServletRequest.class)))
				.thenReturn(new OAuthLoginResult(
						new TokenPair(
								new AccessToken("access-token", "Bearer", 3600),
								new RefreshToken("refresh-token", 604800)),
						user));

		mockMvc.perform(post("/api/v1/auth/oauth/kakao/login")
						.contentType("application/json")
						.content("""
								{
								  "code": "authorization-code",
								  "state": "signed-state"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.accessToken.token").value("access-token"))
				.andExpect(jsonPath("$.data.userId").value("7"))
				.andExpect(jsonPath("$.data.nickname").value("준서초이"))
				.andExpect(jsonPath("$.data.provider").value("KAKAO"))
				.andExpect(jsonPath("$.data.onboardingCompleted").value(false))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("refresh_token=refresh-token")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("Path=/")));
	}

	@Test
	void refreshRotatesCookieAndReturnsApiResponse() throws Exception {
		UserEntity user = UserEntity.oauth(
				"kakao",
				"12345",
				"user@example.com",
				"준서초이",
				"https://example.com/profile.png");
		ReflectionTestUtils.setField(user, "id", 7L);
		when(tokenService.rotate("old-refresh-token"))
				.thenReturn(new TokenRefreshResult(
						new TokenPair(
								new AccessToken("new-access-token", "Bearer", 1800),
								new RefreshToken("new-refresh-token", 604800)),
						user));

		mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", "old-refresh-token")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value("Token refreshed successfully"))
				.andExpect(jsonPath("$.data.accessToken.token").value("new-access-token"))
				.andExpect(jsonPath("$.data.userId").value("7"))
				.andExpect(jsonPath("$.data.nickname").value("준서초이"))
				.andExpect(jsonPath("$.data.provider").value("KAKAO"))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("refresh_token=new-refresh-token")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("HttpOnly")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("Path=/")));
	}

	@Test
	void refreshRejectsMissingCookieWithApiResponseAndClearsCookie() throws Exception {
		mockMvc.perform(post("/api/v1/auth/refresh"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Invalid refresh token"))
				.andExpect(jsonPath("$.data.errorCode").value("INVALID_REFRESH_TOKEN"))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("Max-Age=0")));
	}

	@Test
	void refreshRejectsInvalidCookieWithApiResponseAndClearsCookie() throws Exception {
		when(tokenService.rotate(anyString())).thenThrow(new InvalidRefreshTokenException());

		mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", "reused-token")))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Invalid refresh token"))
				.andExpect(jsonPath("$.data.errorCode").value("INVALID_REFRESH_TOKEN"))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("Max-Age=0")));
	}

	@Test
	void logoutRevokesRefreshTokenAndReturnsApiResponse() throws Exception {
		mockMvc.perform(post("/api/v1/auth/logout")
						.cookie(new Cookie("refresh_token", "refresh-token")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value("Logout completed successfully"))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("Max-Age=0")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("Path=/")));

		verify(tokenService).logout("refresh-token");
	}
}
