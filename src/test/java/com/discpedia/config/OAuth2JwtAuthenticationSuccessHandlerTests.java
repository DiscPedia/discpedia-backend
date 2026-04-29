package com.discpedia.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.discpedia.dto.auth.AccessToken;
import com.discpedia.dto.auth.AuthTokenResponse;
import com.discpedia.dto.auth.OAuthLoginResult;
import com.discpedia.dto.auth.RefreshToken;
import com.discpedia.dto.auth.TokenPair;
import com.discpedia.entity.UserEntity;
import com.discpedia.service.auth.OAuthLoginService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import tools.jackson.databind.ObjectMapper;

class OAuth2JwtAuthenticationSuccessHandlerTests {

	@Test
	void htmlOAuthLoginStoresTokenInSessionAndRedirectsToMe() throws Exception {
		OAuthLoginService oauthLoginService = mock(OAuthLoginService.class);
		OAuth2JwtAuthenticationSuccessHandler handler = new OAuth2JwtAuthenticationSuccessHandler(
				oauthLoginService,
				new RefreshTokenCookieFactory(jwtProperties()),
				new ObjectMapper());
		UserEntity user = user();
		when(oauthLoginService.login(eq("google"), any())).thenReturn(oauthLoginResult(user));
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE);
		MockHttpServletResponse response = new MockHttpServletResponse();

		handler.onAuthenticationSuccess(request, response, authentication());

		assertThat(response.getRedirectedUrl()).isEqualTo("/me");
		assertThat(response.getHeader("Set-Cookie")).contains("refresh_token=refresh-token");
		assertThat(request.getSession().getAttribute(OAuth2JwtAuthenticationSuccessHandler.AUTH_RESPONSE_SESSION_ATTRIBUTE))
				.isEqualTo(AuthTokenResponse.of(
						new AccessToken("jwt-access-token", "Bearer", 1800),
						user));
	}

	@Test
	void jsonOAuthLoginReturnsTokenResponseBody() throws Exception {
		OAuthLoginService oauthLoginService = mock(OAuthLoginService.class);
		OAuth2JwtAuthenticationSuccessHandler handler = new OAuth2JwtAuthenticationSuccessHandler(
				oauthLoginService,
				new RefreshTokenCookieFactory(jwtProperties()),
				new ObjectMapper());
		when(oauthLoginService.login(eq("google"), any())).thenReturn(oauthLoginResult(user()));
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
		MockHttpServletResponse response = new MockHttpServletResponse();

		handler.onAuthenticationSuccess(request, response, authentication());

		assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
		assertThat(response.getContentType()).isEqualTo(MediaType.APPLICATION_JSON_VALUE);
		assertThat(response.getRedirectedUrl()).isNull();
		assertThat(response.getContentAsString()).contains("jwt-access-token");
	}

	private static OAuth2AuthenticationToken authentication() {
		return new OAuth2AuthenticationToken(
				oauth2User(),
				List.of(new SimpleGrantedAuthority("ROLE_USER")),
				"google");
	}

	private static OAuth2User oauth2User() {
		return new DefaultOAuth2User(
				List.of(new SimpleGrantedAuthority("ROLE_USER")),
				Map.of("sub", "google-sub-1"),
				"sub");
	}

	private static OAuthLoginResult oauthLoginResult(UserEntity user) {
		return new OAuthLoginResult(
				new TokenPair(
						new AccessToken("jwt-access-token", "Bearer", 1800),
						new RefreshToken("refresh-token", 604800)),
				user);
	}

	private static UserEntity user() {
		return UserEntity.oauth(
				"google",
				"google-sub-1",
				"user@example.com",
				"Google User",
				"https://example.com/google.png");
	}

	private static JwtProperties jwtProperties() {
		JwtProperties properties = new JwtProperties();
		properties.setRefreshCookieName("refresh_token");
		properties.setRefreshCookiePath("/auth");
		properties.setRefreshCookieSameSite("Strict");
		return properties;
	}
}
