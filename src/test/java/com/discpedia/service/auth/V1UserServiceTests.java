package com.discpedia.service.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.discpedia.dto.v1.V1UserDtos.UpdateProfileRequest;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest(properties = {
		"spring.jpa.hibernate.ddl-auto=validate",
		"spring.flyway.enabled=true"
})
@Import(V1UserService.class)
class V1UserServiceTests {

	@Autowired
	private V1UserService userService;

	@Autowired
	private UserRepository userRepository;

	@Test
	void findsAuthenticatedUserProfileWithZeroPhaseOneStats() {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"12345",
				"user@example.com",
				"OAuth Name",
				"https://example.com/oauth.png"));

		var profile = userService.getProfile(user.getId());

		assertThat(profile.userId()).isEqualTo(user.getId().toString());
		assertThat(profile.nickname()).isEqualTo("OAuth Name");
		assertThat(profile.profileImageUrl()).isEqualTo("https://example.com/oauth.png");
		assertThat(profile.provider()).isEqualTo("KAKAO");
		assertThat(profile.onboardingCompleted()).isFalse();
		assertThat(profile.stats().collectionCount()).isZero();
		assertThat(profile.stats().wishlistCount()).isZero();
		assertThat(profile.stats().reviewCount()).isZero();
	}

	@Test
	void updatesAuthenticatedUserProfilePartially() {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"google",
				"google-sub-1",
				"user@example.com",
				"OAuth Name",
				"https://example.com/oauth.png"));

		var profile = userService.updateProfile(
				user.getId(),
				new UpdateProfileRequest("레코드콜렉터", "인디 록 매니아", null));

		assertThat(profile.nickname()).isEqualTo("레코드콜렉터");
		assertThat(profile.bio()).isEqualTo("인디 록 매니아");
		assertThat(profile.profileImageUrl()).isEqualTo("https://example.com/oauth.png");
	}
}
