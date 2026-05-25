package com.discpedia.service.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.discpedia.config.JwtProperties;
import com.discpedia.config.OAuthClientProperties;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;

class V1OAuthAuthorizationServiceTests {

	private final JwtProperties jwtProperties = jwtProperties();
	private final V1OAuthStateService stateService = new V1OAuthStateService(jwtProperties);

	@Test
	void authorizeUsesConfiguredRedirectBaseUrl() {
		OAuthClientProperties properties = new OAuthClientProperties();
		properties.setRedirectBaseUrl("http://localhost:5173");
		V1OAuthAuthorizationService service = new V1OAuthAuthorizationService(
				new InMemoryClientRegistrationRepository(kakaoRegistration()),
				stateService,
				properties);

		var result = service.authorize("kakao", request("https", "discpedia.roundtable02.com", 443));

		assertThat(result.redirectUri()).isEqualTo("http://localhost:5173/login/oauth2/code/kakao");
		assertThat(result.authorizationUrl()).contains("redirect_uri=http://localhost:5173/login/oauth2/code/kakao");
	}

	@Test
	void authorizeUsesMatchingOriginFromConfiguredRedirectBaseUrls() {
		OAuthClientProperties properties = new OAuthClientProperties();
		properties.setRedirectBaseUrls(List.of(
				"http://localhost:5173",
				"https://discpedia-frontend.vercel.app"));
		V1OAuthAuthorizationService service = new V1OAuthAuthorizationService(
				new InMemoryClientRegistrationRepository(kakaoRegistration()),
				stateService,
				properties);
		MockHttpServletRequest request = request("https", "discpedia.roundtable02.com", 443);
		request.addHeader("Origin", "https://discpedia-frontend.vercel.app");

		var result = service.authorize("kakao", request);

		assertThat(result.redirectUri()).isEqualTo("https://discpedia-frontend.vercel.app/login/oauth2/code/kakao");
		assertThat(result.authorizationUrl()).contains("redirect_uri=https://discpedia-frontend.vercel.app/login/oauth2/code/kakao");
	}

	@Test
	void authorizeReplacesActionPlaceholderForGoogleDefaultRedirectUri() {
		OAuthClientProperties properties = new OAuthClientProperties();
		properties.setRedirectBaseUrls(List.of(
				"http://localhost:5173",
				"https://discpedia-frontend.vercel.app"));
		V1OAuthAuthorizationService service = new V1OAuthAuthorizationService(
				new InMemoryClientRegistrationRepository(googleRegistration()),
				stateService,
				properties);
		MockHttpServletRequest request = request("https", "discpedia.roundtable02.com", 443);
		request.addHeader("Origin", "https://discpedia-frontend.vercel.app");

		var result = service.authorize("google", request);

		assertThat(result.redirectUri()).isEqualTo("https://discpedia-frontend.vercel.app/login/oauth2/code/google");
		assertThat(result.authorizationUrl()).contains("redirect_uri=https://discpedia-frontend.vercel.app/login/oauth2/code/google");
	}

	@Test
	void authorizeFallsBackToFirstConfiguredRedirectBaseUrlWhenOriginIsNotAllowed() {
		OAuthClientProperties properties = new OAuthClientProperties();
		properties.setRedirectBaseUrls(List.of(
				"http://localhost:5173",
				"https://discpedia-frontend.vercel.app"));
		V1OAuthAuthorizationService service = new V1OAuthAuthorizationService(
				new InMemoryClientRegistrationRepository(kakaoRegistration()),
				stateService,
				properties);
		MockHttpServletRequest request = request("https", "discpedia.roundtable02.com", 443);
		request.addHeader("Origin", "https://unknown.example.com");

		var result = service.authorize("kakao", request);

		assertThat(result.redirectUri()).isEqualTo("http://localhost:5173/login/oauth2/code/kakao");
	}

	@Test
	void authorizeFallsBackToRequestBaseUrlWhenRedirectBaseUrlIsBlank() {
		OAuthClientProperties properties = new OAuthClientProperties();
		V1OAuthAuthorizationService service = new V1OAuthAuthorizationService(
				new InMemoryClientRegistrationRepository(kakaoRegistration()),
				stateService,
				properties);

		var result = service.authorize("kakao", request("https", "discpedia.roundtable02.com", 443));

		assertThat(result.redirectUri()).isEqualTo("https://discpedia.roundtable02.com/login/oauth2/code/kakao");
	}

	@Test
	void redirectUriTrimsTrailingSlashFromConfiguredRedirectBaseUrl() {
		OAuthClientProperties properties = new OAuthClientProperties();
		properties.setRedirectBaseUrl("http://localhost:5173/");
		V1OAuthAuthorizationService service = new V1OAuthAuthorizationService(
				new InMemoryClientRegistrationRepository(kakaoRegistration()),
				stateService,
				properties);

		String redirectUri = service.redirectUri(
				kakaoRegistration(),
				request("https", "discpedia.roundtable02.com", 443));

		assertThat(redirectUri).isEqualTo("http://localhost:5173/login/oauth2/code/kakao");
	}

	private static MockHttpServletRequest request(String scheme, String serverName, int port) {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/oauth/kakao/authorize");
		request.setScheme(scheme);
		request.setServerName(serverName);
		request.setServerPort(port);
		return request;
	}

	private static ClientRegistration kakaoRegistration() {
		return ClientRegistration.withRegistrationId("kakao")
				.clientId("test-kakao-client-id")
				.clientSecret("test-kakao-client-secret")
				.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
				.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
				.redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
				.authorizationUri("https://kauth.kakao.com/oauth/authorize")
				.tokenUri("https://kauth.kakao.com/oauth/token")
				.userInfoUri("https://kapi.kakao.com/v2/user/me")
				.userNameAttributeName("id")
				.scope("profile_nickname", "profile_image", "account_email")
				.build();
	}

	private static ClientRegistration googleRegistration() {
		return ClientRegistration.withRegistrationId("google")
				.clientId("test-google-client-id")
				.clientSecret("test-google-client-secret")
				.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
				.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
				.redirectUri("{baseUrl}/{action}/oauth2/code/{registrationId}")
				.authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
				.tokenUri("https://oauth2.googleapis.com/token")
				.userInfoUri("https://openidconnect.googleapis.com/v1/userinfo")
				.userNameAttributeName("sub")
				.scope("openid", "profile", "email")
				.build();
	}

	private static JwtProperties jwtProperties() {
		JwtProperties properties = new JwtProperties();
		properties.setSecret("test-jwt-secret-key-for-discpedia-1234567890");
		return properties;
	}
}
