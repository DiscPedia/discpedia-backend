package com.discpedia.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.discpedia.entity.RefreshTokenEntity;
import com.discpedia.entity.UserEntity;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class RefreshTokenRepositoryTests {

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private RefreshTokenRepository refreshTokenRepository;

	@Test
	void findsRefreshTokenByHash() {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"google",
				"google-sub-1",
				"user@example.com",
				"Google User",
				"https://example.com/google.png"));
		RefreshTokenEntity refreshToken = refreshTokenRepository.save(RefreshTokenEntity.create(
				user,
				"token-hash",
				"family-id",
				Instant.now().plusSeconds(3600)));

		assertThat(refreshTokenRepository.findByTokenHash("token-hash"))
				.contains(refreshToken);
		assertThat(refreshTokenRepository.findByUserIdAndFamilyId(user.getId(), "family-id"))
				.containsExactly(refreshToken);
	}

	@Test
	void rejectsDuplicateTokenHash() {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"google",
				"google-sub-1",
				"user@example.com",
				"Google User",
				"https://example.com/google.png"));
		refreshTokenRepository.save(RefreshTokenEntity.create(
				user,
				"token-hash",
				"family-id",
				Instant.now().plusSeconds(3600)));

		assertThatThrownBy(() -> {
			refreshTokenRepository.save(RefreshTokenEntity.create(
					user,
					"token-hash",
					"another-family-id",
					Instant.now().plusSeconds(3600)));
			refreshTokenRepository.flush();
		})
				.isInstanceOf(DataIntegrityViolationException.class);
	}
}
