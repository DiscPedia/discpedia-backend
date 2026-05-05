package com.discpedia.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.discpedia.dto.auth.AccessToken;
import com.discpedia.dto.auth.OAuthLoginResult;
import com.discpedia.dto.auth.RefreshToken;
import com.discpedia.dto.auth.TokenPair;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

@ExtendWith(MockitoExtension.class)
class OAuthLoginServiceTests {

	@Mock
	private UserRepository userRepository;

	@Mock
	private TokenService tokenService;

	@Test
	void savesNewOAuthUserAndIssuesTokenPair() {
		OAuthLoginService loginService = new OAuthLoginService(
				new OAuthUserProfileService(),
				userRepository,
				tokenService);
		OAuth2User oauth2User = oauth2User(Map.of(
				"sub", "google-sub-1",
				"email", "user@example.com",
				"name", "Google User",
				"picture", "https://example.com/google.png"),
				"sub");
		TokenPair tokenPair = tokenPair();
		when(userRepository.findByProviderAndProviderId("google", "google-sub-1")).thenReturn(Optional.empty());
		when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(tokenService.issue(any(UserEntity.class))).thenReturn(tokenPair);

		OAuthLoginResult result = loginService.login("google", oauth2User);

		assertThat(result.tokenPair()).isSameAs(tokenPair);
		assertThat(result.user().getProvider()).isEqualTo("google");
		assertThat(result.user().getProviderId()).isEqualTo("google-sub-1");
		verify(userRepository).save(any(UserEntity.class));
	}

	@Test
	void updatesExistingOAuthUserAndIssuesTokenPair() {
		OAuthLoginService loginService = new OAuthLoginService(
				new OAuthUserProfileService(),
				userRepository,
				tokenService);
		UserEntity existing = UserEntity.oauth(
				"kakao",
				"12345",
				"before@example.com",
				"Before",
				"https://example.com/before.png");
		existing.updateClientProfile("내 닉네임", "내 소개", "https://example.com/client.png");
		TokenPair tokenPair = tokenPair();
		when(userRepository.findByProviderAndProviderId("kakao", "12345")).thenReturn(Optional.of(existing));
		when(tokenService.issue(existing)).thenReturn(tokenPair);

		OAuthLoginResult result = loginService.login("kakao", kakaoUser(
				"12345",
				"after@example.com",
				"After",
				"https://example.com/after.png"));

		verify(userRepository, never()).save(any(UserEntity.class));
		assertThat(result.user()).isSameAs(existing);
		assertThat(result.user().getEmail()).isEqualTo("after@example.com");
		assertThat(result.user().getName()).isEqualTo("After");
		assertThat(result.user().getPictureUrl()).isEqualTo("https://example.com/after.png");
		assertThat(result.user().getNickname()).isEqualTo("내 닉네임");
		assertThat(result.user().getBio()).isEqualTo("내 소개");
		assertThat(result.user().getProfileImageUrl()).isEqualTo("https://example.com/client.png");
		assertThat(result.tokenPair()).isSameAs(tokenPair);
	}

	private static TokenPair tokenPair() {
		return new TokenPair(
				new AccessToken("access-token", "Bearer", 3600),
				new RefreshToken("refresh-token", 604800));
	}

	private static OAuth2User kakaoUser(String id, String email, String nickname, String pictureUrl) {
		return oauth2User(Map.of(
				"id", id,
				"kakao_account", Map.of(
						"email", email,
						"profile", Map.of(
								"nickname", nickname,
								"profile_image_url", pictureUrl))),
				"id");
	}

	private static OAuth2User oauth2User(Map<String, Object> attributes, String nameAttributeKey) {
		return new DefaultOAuth2User(
				List.of(new SimpleGrantedAuthority("ROLE_USER")),
				attributes,
				nameAttributeKey);
	}
}
