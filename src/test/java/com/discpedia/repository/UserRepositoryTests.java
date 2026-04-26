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
}
