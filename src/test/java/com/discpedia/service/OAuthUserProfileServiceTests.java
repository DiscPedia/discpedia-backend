package com.discpedia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
class OAuthUserProfileServiceTests {

	@Mock
	private UserRepository userRepository;

	@Test
	void savesGoogleUserFromFlatProfileAttributes() {
		OAuthUserProfileService profileService = new OAuthUserProfileService(userRepository);
		when(userRepository.findByProviderAndProviderId("google", "google-sub-1")).thenReturn(Optional.empty());
		when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
		OAuth2User oauth2User = oauth2User(Map.of(
				"sub", "google-sub-1",
				"email", "user@example.com",
				"name", "Google User",
				"picture", "https://example.com/google.png"),
				"sub");

		UserEntity saved = profileService.saveOrUpdate("google", oauth2User);

		assertThat(saved.getProvider()).isEqualTo("google");
		assertThat(saved.getProviderId()).isEqualTo("google-sub-1");
		assertThat(saved.getEmail()).isEqualTo("user@example.com");
		assertThat(saved.getName()).isEqualTo("Google User");
		assertThat(saved.getPictureUrl()).isEqualTo("https://example.com/google.png");
	}

	@Test
	void savesKakaoUserFromNestedProfileAttributes() {
		OAuthUserProfileService profileService = new OAuthUserProfileService(userRepository);
		when(userRepository.findByProviderAndProviderId("kakao", "12345")).thenReturn(Optional.empty());
		when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
		OAuth2User oauth2User = kakaoUser(
				"12345",
				"user@example.com",
				"Kakao User",
				"https://example.com/kakao.png");

		UserEntity saved = profileService.saveOrUpdate("kakao", oauth2User);

		assertThat(saved.getProvider()).isEqualTo("kakao");
		assertThat(saved.getProviderId()).isEqualTo("12345");
		assertThat(saved.getEmail()).isEqualTo("user@example.com");
		assertThat(saved.getName()).isEqualTo("Kakao User");
		assertThat(saved.getPictureUrl()).isEqualTo("https://example.com/kakao.png");
	}

	@Test
	void updatesKakaoUserWithSameProviderId() {
		OAuthUserProfileService profileService = new OAuthUserProfileService(userRepository);
		UserEntity existing = UserEntity.oauth(
				"kakao",
				"12345",
				"before@example.com",
				"Before",
				"https://example.com/before.png");
		when(userRepository.findByProviderAndProviderId("kakao", "12345")).thenReturn(Optional.of(existing));

		UserEntity updated = profileService.saveOrUpdate("kakao", kakaoUser(
				"12345",
				"after@example.com",
				"After",
				"https://example.com/after.png"));

		verify(userRepository, never()).save(any(UserEntity.class));
		assertThat(updated.getEmail()).isEqualTo("after@example.com");
		assertThat(updated.getName()).isEqualTo("After");
		assertThat(updated.getPictureUrl()).isEqualTo("https://example.com/after.png");
	}

	@Test
	void rejectsKakaoUserWithoutId() {
		OAuthUserProfileService profileService = new OAuthUserProfileService(userRepository);
		OAuth2User oauth2User = oauth2User(Map.of(
				"kakao_account", Map.of(
						"email", "user@example.com",
						"profile", Map.of("nickname", "Kakao User"))),
				"kakao_account");

		assertThatThrownBy(() -> profileService.saveOrUpdate("kakao", oauth2User))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Kakao profile is missing id");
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
