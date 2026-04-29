package com.discpedia.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.discpedia.dto.auth.OAuthUserProfile;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

class OAuthUserProfileServiceTests {

	@Test
	void extractsGoogleUserFromFlatProfileAttributes() {
		OAuthUserProfileService profileService = new OAuthUserProfileService();
		OAuth2User oauth2User = oauth2User(Map.of(
				"sub", "google-sub-1",
				"email", "user@example.com",
				"name", "Google User",
				"picture", "https://example.com/google.png"),
				"sub");

		OAuthUserProfile profile = profileService.extract("google", oauth2User);

		assertThat(profile.provider()).isEqualTo("google");
		assertThat(profile.providerId()).isEqualTo("google-sub-1");
		assertThat(profile.email()).isEqualTo("user@example.com");
		assertThat(profile.name()).isEqualTo("Google User");
		assertThat(profile.pictureUrl()).isEqualTo("https://example.com/google.png");
	}

	@Test
	void extractsKakaoUserFromNestedProfileAttributes() {
		OAuthUserProfileService profileService = new OAuthUserProfileService();
		OAuth2User oauth2User = kakaoUser(
				"12345",
				"user@example.com",
				"Kakao User",
				"https://example.com/kakao.png");

		OAuthUserProfile profile = profileService.extract("kakao", oauth2User);

		assertThat(profile.provider()).isEqualTo("kakao");
		assertThat(profile.providerId()).isEqualTo("12345");
		assertThat(profile.email()).isEqualTo("user@example.com");
		assertThat(profile.name()).isEqualTo("Kakao User");
		assertThat(profile.pictureUrl()).isEqualTo("https://example.com/kakao.png");
	}

	@Test
	void rejectsKakaoUserWithoutId() {
		OAuthUserProfileService profileService = new OAuthUserProfileService();
		OAuth2User oauth2User = oauth2User(Map.of(
				"kakao_account", Map.of(
						"email", "user@example.com",
						"profile", Map.of("nickname", "Kakao User"))),
				"kakao_account");

		assertThatThrownBy(() -> profileService.extract("kakao", oauth2User))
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
