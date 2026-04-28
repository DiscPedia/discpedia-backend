package com.discpedia.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.service.AladinMusicReleaseImportResult;
import com.discpedia.service.AladinMusicReleaseImportService;
import com.discpedia.service.OAuthUserProfileService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.oidc.IdTokenClaimNames;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AladinMusicReleaseImportService importService;

	@Test
	void homeIsPublic() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("discpedia"))
				.andExpect(jsonPath("$.status").value("ok"))
				.andExpect(jsonPath("$.googleLoginUrl").value("/oauth2/authorization/google"))
				.andExpect(jsonPath("$.kakaoLoginUrl").value("/oauth2/authorization/kakao"));
	}

	@Test
	void meRedirectsToLoginWhenAnonymous() throws Exception {
		mockMvc.perform(get("/me"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void meAllowsJwtBearerToken() throws Exception {
		mockMvc.perform(get("/me").with(jwt().jwt(jwt -> jwt
						.subject("1")
						.claim("provider", "google")
						.claim("providerId", "google-sub-1")
						.claim("email", "user@example.com")
						.claim("name", "Google User"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.subject").value("1"))
				.andExpect(jsonPath("$.provider").value("google"))
				.andExpect(jsonPath("$.providerId").value("google-sub-1"))
				.andExpect(jsonPath("$.email").value("user@example.com"))
				.andExpect(jsonPath("$.name").value("Google User"));
	}

	@Test
	void aladinMusicImportRedirectsToLoginWhenAnonymous() throws Exception {
		mockMvc.perform(post("/admin/aladin/music-new-releases/import").with(csrf()))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void openApiDocsArePublic() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/admin/aladin/music-new-releases/import'].post.summary")
						.value("알라딘 음반 신간 수집"));
	}

	@Test
	void aladinMusicImportAllowsAuthenticatedUser() throws Exception {
		when(importService.importNewReleases())
				.thenReturn(new AladinMusicReleaseImportResult(2, 2, true));

		mockMvc.perform(post("/admin/aladin/music-new-releases/import")
						.with(jwt().jwt(jwt -> jwt.subject("1"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fetchedCount").value(2))
				.andExpect(jsonPath("$.savedCount").value(2))
				.andExpect(jsonPath("$.stoppedByExistingItem").value(true));
	}

	@Test
	void oidcUserServiceSavesGoogleUserProfile() {
		OAuthUserProfileService profileService = mock(OAuthUserProfileService.class);
		OAuth2UserService<OidcUserRequest, OidcUser> delegate = mockOidcUserService();
		OAuth2UserService<OidcUserRequest, OidcUser> service =
				SecurityConfig.oidcUserService(profileService, delegate);
		OidcUser oidcUser = oidcUser();
		OidcUserRequest request = oidcUserRequest();
		when(delegate.loadUser(request)).thenReturn(oidcUser);

		OidcUser loaded = service.loadUser(request);

		assertThat(loaded).isSameAs(oidcUser);
		verify(profileService).saveOrUpdate("google", oidcUser);
	}

	@SuppressWarnings("unchecked")
	private static OAuth2UserService<OidcUserRequest, OidcUser> mockOidcUserService() {
		return mock(OAuth2UserService.class);
	}

	private static OidcUser oidcUser() {
		OidcIdToken idToken = idToken();
		return new DefaultOidcUser(
				List.of(new SimpleGrantedAuthority("ROLE_USER")),
				idToken,
				IdTokenClaimNames.SUB);
	}

	private static OidcUserRequest oidcUserRequest() {
		ClientRegistration registration = ClientRegistration.withRegistrationId("google")
				.clientId("client-id")
				.clientSecret("client-secret")
				.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
				.redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
				.authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
				.tokenUri("https://oauth2.googleapis.com/token")
				.jwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
				.issuerUri("https://accounts.google.com")
				.userNameAttributeName(IdTokenClaimNames.SUB)
				.scope("openid", "profile", "email")
				.build();
		OAuth2AccessToken accessToken = new OAuth2AccessToken(
				OAuth2AccessToken.TokenType.BEARER,
				"access-token",
				Instant.now(),
				Instant.now().plusSeconds(60));
		return new OidcUserRequest(registration, accessToken, idToken());
	}

	private static OidcIdToken idToken() {
		Instant issuedAt = Instant.now();
		return new OidcIdToken(
				"id-token",
				issuedAt,
				issuedAt.plusSeconds(60),
				Map.of(
						IdTokenClaimNames.SUB, "google-sub-1",
						"email", "user@example.com",
						"name", "Google User",
						"picture", "https://example.com/google.png"));
	}
}
