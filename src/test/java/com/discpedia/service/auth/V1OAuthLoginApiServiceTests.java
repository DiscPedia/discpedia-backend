package com.discpedia.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.discpedia.dto.auth.AccessToken;
import com.discpedia.dto.auth.OAuthLoginResult;
import com.discpedia.dto.auth.RefreshToken;
import com.discpedia.dto.auth.TokenPair;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;

class V1OAuthLoginApiServiceTests {

	@Test
	void validatesStateFetchesProviderProfileAndDelegatesOAuthLogin() {
		V1OAuthAuthorizationService authorizationService = mock(V1OAuthAuthorizationService.class);
		V1OAuthStateService stateService = mock(V1OAuthStateService.class);
		V1OAuthProviderClient providerClient = mock(V1OAuthProviderClient.class);
		OAuthLoginService oauthLoginService = mock(OAuthLoginService.class);
		V1OAuthLoginApiService service = new V1OAuthLoginApiService(
				authorizationService,
				stateService,
				providerClient,
				oauthLoginService);
		ClientRegistration registration = kakaoRegistration();
		HttpServletRequest request = new MockHttpServletRequest();
		var oauth2User = new DefaultOAuth2User(
				List.of(new SimpleGrantedAuthority("ROLE_USER")),
				Map.of("id", "12345"),
				"id");
		OAuthLoginResult expected = new OAuthLoginResult(
				new TokenPair(new AccessToken("access-token", "Bearer", 3600), new RefreshToken("refresh-token", 604800)),
				UserEntity.oauth("kakao", "12345", null, "준서초이", null));
		when(authorizationService.clientRegistration("kakao")).thenReturn(registration);
		when(authorizationService.redirectUri(registration, request)).thenReturn("http://localhost/login/oauth2/code/kakao");
		when(providerClient.fetchUser(registration, "authorization-code", "http://localhost/login/oauth2/code/kakao"))
				.thenReturn(oauth2User);
		when(oauthLoginService.login("kakao", oauth2User)).thenReturn(expected);

		OAuthLoginResult result = service.login("kakao", "authorization-code", "signed-state", request);

		assertThat(result).isSameAs(expected);
	}

	@Test
	void mapsInvalidStateToV1ApiException() {
		V1OAuthAuthorizationService authorizationService = mock(V1OAuthAuthorizationService.class);
		V1OAuthStateService stateService = mock(V1OAuthStateService.class);
		V1OAuthLoginApiService service = new V1OAuthLoginApiService(
				authorizationService,
				stateService,
				mock(V1OAuthProviderClient.class),
				mock(OAuthLoginService.class));
		when(stateService.validate(any(), any())).thenThrow(new IllegalArgumentException("Invalid OAuth state"));

		assertThatThrownBy(() -> service.login("kakao", "authorization-code", "bad-state", new MockHttpServletRequest()))
				.isInstanceOf(V1ApiException.class)
				.hasMessage("Invalid OAuth state");
	}

	private static ClientRegistration kakaoRegistration() {
		return ClientRegistration.withRegistrationId("kakao")
				.clientId("client-id")
				.clientSecret("client-secret")
				.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
				.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
				.redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
				.authorizationUri("https://kauth.kakao.com/oauth/authorize")
				.tokenUri("https://kauth.kakao.com/oauth/token")
				.userInfoUri("https://kapi.kakao.com/v2/user/me")
				.userNameAttributeName("id")
				.scope("profile_nickname")
				.build();
	}
}
