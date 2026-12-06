package com.discpedia.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.dto.aladin.AladinMusicReleaseImportResult;
import com.discpedia.dto.auth.AccessToken;
import com.discpedia.dto.auth.AuthTokenResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumSearchResponse;
import com.discpedia.dto.v1.V1ArtistDtos.ArtistSearchResponse;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.aladin.AladinMusicReleaseImportService;
import com.discpedia.service.v1.V1AlbumService;
import com.discpedia.service.v1.V1ArtistService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class SecurityConfigTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AladinMusicReleaseImportService importService;

	@MockitoBean
	private V1AlbumService albumService;

	@MockitoBean
	private V1ArtistService artistService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private OAuth2UserService<?, ?> oauth2UserService;

	@Autowired
	private OidcUserService oidcUserService;

	@Test
	void homeIsPublic() throws Exception {
		mockMvc.perform(get("/").accept(MediaType.TEXT_HTML))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Discpedia")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("/oauth2/authorization/google")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("/oauth2/authorization/kakao")));
	}

	@Test
	void homeApiIsPublic() throws Exception {
		mockMvc.perform(get("/").accept(MediaType.APPLICATION_JSON))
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
		mockMvc.perform(get("/me").accept(MediaType.APPLICATION_JSON).with(jwt().jwt(jwt -> jwt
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
	void mePageShowsOAuthLoginTokenFromSession() throws Exception {
		UserEntity user = UserEntity.oauth(
				"google",
				"google-sub-1",
				"user@example.com",
				"Google User",
				"https://example.com/google.png");

		mockMvc.perform(get("/me")
						.accept(MediaType.TEXT_HTML)
						.with(oauth2Login())
						.sessionAttr(
								OAuth2JwtAuthenticationSuccessHandler.AUTH_RESPONSE_SESSION_ATTRIBUTE,
								AuthTokenResponse.of(new AccessToken("jwt-access-token", "Bearer", 1800), user)))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Google User")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("user@example.com")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("jwt-access-token")));
	}

	@Test
	void aladinMusicImportRedirectsToLoginWhenAnonymous() throws Exception {
		mockMvc.perform(post("/admin/aladin/music-new-releases/import").with(csrf()))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void albumsRedirectsToLoginWhenAnonymous() throws Exception {
		mockMvc.perform(get("/api/v1/aladin").param("q", "iu"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void v1AuthRefreshIsPublicForRefreshCookieRotation() throws Exception {
		mockMvc.perform(post("/api/v1/auth/refresh"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.data.errorCode").value("INVALID_REFRESH_TOKEN"));
	}

	@Test
	void legacyAuthRefreshAndLogoutAreRemoved() throws Exception {
		mockMvc.perform(post("/auth/refresh").with(jwt()))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/auth/logout").with(jwt()))
				.andExpect(status().isNotFound());
	}

	@Test
	void v1LocalLoginIsNotPublic() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Authentication required"))
				.andExpect(jsonPath("$.data.status").value(401))
				.andExpect(jsonPath("$.data.error").value("Unauthorized"))
				.andExpect(jsonPath("$.data.errorCode").value("UNAUTHORIZED"))
				.andExpect(jsonPath("$.data.path").value("/api/v1/auth/login"));
	}

	@Test
	void v1LocalSignupIsNotPublic() throws Exception {
		mockMvc.perform(post("/api/v1/auth/signup")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Authentication required"))
				.andExpect(jsonPath("$.data.status").value(401))
				.andExpect(jsonPath("$.data.error").value("Unauthorized"))
				.andExpect(jsonPath("$.data.errorCode").value("UNAUTHORIZED"))
				.andExpect(jsonPath("$.data.path").value("/api/v1/auth/signup"));
	}

	@Test
	void v1OAuthAuthorizeIsPublic() throws Exception {
		mockMvc.perform(get("/api/v1/auth/oauth/kakao/authorize"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.provider").value("kakao"));
	}

	@Test
	void v1ProtectedApiReturnsApiResponseAuthenticationErrorWhenAnonymous() throws Exception {
		mockMvc.perform(get("/api/v1/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Authentication required"))
				.andExpect(jsonPath("$.data.status").value(401))
				.andExpect(jsonPath("$.data.error").value("Unauthorized"))
				.andExpect(jsonPath("$.data.errorCode").value("UNAUTHORIZED"))
				.andExpect(jsonPath("$.data.path").value("/api/v1/me"));
	}

	@Test
	void v1LogoutIsPublicForRefreshCookieCleanup() throws Exception {
		mockMvc.perform(post("/api/v1/auth/logout"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true));
	}

	@Test
	void v1MeAllowsJwtBearerToken() throws Exception {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"v1-me-user",
				"user@example.com",
				"OAuth Name",
				"https://example.com/oauth.png"));

		mockMvc.perform(get("/api/v1/me").with(jwt().jwt(jwt -> jwt.subject(user.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.userId").value(user.getId().toString()))
				.andExpect(jsonPath("$.data.nickname").value("OAuth Name"))
				.andExpect(jsonPath("$.data.provider").value("KAKAO"))
				.andExpect(jsonPath("$.data.stats.collectionCount").value(0))
				.andExpect(jsonPath("$.data.stats.wishlistCount").value(0))
					.andExpect(jsonPath("$.data.stats.reviewCount").value(0));
	}

	@Test
	void requestLogUsesJwtSubjectAsUser(CapturedOutput output) throws Exception {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"request-log-user",
				"user@example.com",
				"OAuth Name",
				"https://example.com/oauth.png"));

		mockMvc.perform(get("/api/v1/me")
						.header(RequestLoggingFilter.REQUEST_ID_HEADER, "req-user")
						.with(jwt().jwt(jwt -> jwt.subject(user.getId().toString()))))
				.andExpect(status().isOk());

		assertThat(output).contains("http_request_completed user=" + user.getId() + " method=GET path=/api/v1/me status=200 durationMs=");
	}

	@Test
	void v1MePatchIsRemoved() throws Exception {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"google",
				"v1-me-patch-removed-user",
				"user@example.com",
				"OAuth Name",
				"https://example.com/oauth.png"));

		mockMvc.perform(patch("/api/v1/me")
						.with(jwt().jwt(jwt -> jwt.subject(user.getId().toString())))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "nickname": "레코드콜렉터",
								  "bio": "인디 록 매니아"
								}
								"""))
				.andExpect(status().isMethodNotAllowed());
	}

	@Test
	void openApiDocsArePublic() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.servers[0].url")
						.value("https://discpedia.roundtable02.com"))
				.andExpect(jsonPath("$.paths['/admin/aladin/music-new-releases/import'].post.summary")
						.value("알라딘 음반 신간 수집"));
	}

	@Test
	void swaggerCorsPreflightAllowsConfiguredProductionOrigin() throws Exception {
		mockMvc.perform(options("/api/v1/aladin")
						.header("Origin", "https://swagger.example.com")
						.header("Access-Control-Request-Method", "GET")
						.header("Access-Control-Request-Headers", "Authorization"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "https://swagger.example.com"))
				.andExpect(header().string("Access-Control-Allow-Credentials", "true"))
				.andExpect(header().string("Access-Control-Allow-Methods", org.hamcrest.Matchers.containsString("GET")))
				.andExpect(header().string("Access-Control-Allow-Headers", org.hamcrest.Matchers.containsString("Authorization")));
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
	void albumsAllowsAuthenticatedUser() throws Exception {
		when(albumService.searchAlbums("iu", null, 5, 0))
				.thenReturn(new AlbumSearchResponse(5, 0, 0, List.of()));

		mockMvc.perform(get("/api/v1/aladin")
						.param("q", "iu")
						.with(jwt().jwt(jwt -> jwt.subject("1"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.limit").value(5))
				.andExpect(jsonPath("$.items").isArray());
	}

	@Test
	void artistsAllowsAuthenticatedUser() throws Exception {
		when(artistService.searchArtists("iu", 20, 0))
				.thenReturn(new ArtistSearchResponse(20, 0, 0, List.of()));

		mockMvc.perform(get("/api/v1/artists")
						.param("q", "iu")
						.with(jwt().jwt(jwt -> jwt.subject("1"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.limit").value(20))
				.andExpect(jsonPath("$.items").isArray());
	}

	@Test
	void securityConfigUsesProviderUserServicesWithoutProfilePersistence() {
		assertThat(oauth2UserService).isInstanceOf(DefaultOAuth2UserService.class);
		assertThat(oidcUserService).isInstanceOf(OidcUserService.class);
	}
}
