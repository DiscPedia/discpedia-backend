package com.discpedia.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.discpedia.entity.UserEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest(properties = {
		"spring.jpa.hibernate.ddl-auto=validate",
		"spring.flyway.enabled=true"
})
class UserRepositoryTests {

	@Autowired
	private UserRepository userRepository;

	@Test
	void findsUserByProviderAndProviderId() {
		UserEntity saved = userRepository.save(UserEntity.oauth(
				"google",
				"google-sub-1",
				"user@example.com",
				"Test User",
				"https://example.com/picture.png"));

		assertThat(userRepository.findByProviderAndProviderId("google", "google-sub-1"))
				.contains(saved);
		assertThat(saved.getNickname()).isEqualTo("Test User");
		assertThat(saved.getProfileImageUrl()).isEqualTo("https://example.com/picture.png");
		assertThat(saved.isOnboardingCompleted()).isFalse();
	}

	@Test
	void findsKakaoUserByProviderAndProviderId() {
		UserEntity saved = userRepository.save(UserEntity.oauth(
				"kakao",
				"12345",
				"user@example.com",
				"Test User",
				"https://example.com/picture.png"));

		assertThat(userRepository.findByProviderAndProviderId("kakao", "12345"))
				.contains(saved);
	}

	@Test
	void updatesClientProfileFieldsWithoutChangingOAuthProfileFields() {
		UserEntity saved = userRepository.save(UserEntity.oauth(
				"google",
				"google-sub-1",
				"user@example.com",
				"OAuth Name",
				"https://example.com/oauth.png"));

		saved.updateClientProfile("레코드콜렉터", "인디 록 매니아", "https://example.com/client.png");
		userRepository.flush();

		UserEntity found = userRepository.findById(saved.getId()).orElseThrow();
		assertThat(found.getName()).isEqualTo("OAuth Name");
		assertThat(found.getPictureUrl()).isEqualTo("https://example.com/oauth.png");
		assertThat(found.getNickname()).isEqualTo("레코드콜렉터");
		assertThat(found.getBio()).isEqualTo("인디 록 매니아");
		assertThat(found.getProfileImageUrl()).isEqualTo("https://example.com/client.png");
	}
}
