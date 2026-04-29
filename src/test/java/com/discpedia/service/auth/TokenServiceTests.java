package com.discpedia.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.discpedia.config.JwtProperties;
import com.discpedia.dto.auth.AccessToken;
import com.discpedia.dto.auth.RefreshToken;
import com.discpedia.dto.auth.TokenPair;
import com.discpedia.dto.auth.TokenRefreshResult;
import com.discpedia.entity.RefreshTokenEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.InvalidRefreshTokenException;
import com.discpedia.repository.RefreshTokenRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class TokenServiceTests {

	@Mock
	private RefreshTokenRepository refreshTokenRepository;

	@Captor
	private ArgumentCaptor<RefreshTokenEntity> refreshTokenCaptor;

	@Test
	void issuesDecodableAccessTokenAndStoresHashedRefreshTokenForUser() {
		TokenService tokenService = tokenService();
		UserEntity user = user(1L);
		when(refreshTokenRepository.save(any(RefreshTokenEntity.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		TokenPair tokenPair = tokenService.issue(user);
		JwtDecoder decoder = tokenService.jwtDecoder();
		Jwt jwt = decoder.decode(tokenPair.accessToken().token());

		assertThat(tokenPair.accessToken().tokenType()).isEqualTo("Bearer");
		assertThat(tokenPair.accessToken().expiresIn()).isEqualTo(1800);
		assertThat(tokenPair.refreshToken().token()).isNotBlank();
		assertThat(tokenPair.refreshToken().expiresIn()).isEqualTo(604800);
		assertThat(jwt.getSubject()).isEqualTo("1");
		assertThat(jwt.getClaimAsString("provider")).isEqualTo("google");
		assertThat(jwt.getClaimAsString("providerId")).isEqualTo("google-sub-1");
		assertThat(jwt.getClaimAsStringList("roles")).containsExactly("USER");
		assertThat(jwt.getClaimAsString("name")).isEqualTo("Google User");
	}

	@Test
	void rotatesRefreshTokenOnce() {
		TokenService tokenService = tokenService();
		UserEntity user = user(1L);
		TokenPair issued = tokenService.issue(user);
		RefreshTokenEntity stored = captureStoredRefreshToken();
		when(refreshTokenRepository.findByTokenHash(TokenService.sha256(issued.refreshToken().token())))
				.thenReturn(Optional.of(stored));
		when(refreshTokenRepository.save(any(RefreshTokenEntity.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		TokenRefreshResult rotated = tokenService.rotate(issued.refreshToken().token());

		assertThat(stored.getRotatedAt()).isNotNull();
		assertThat(rotated.tokenPair().refreshToken().token()).isNotEqualTo(issued.refreshToken().token());
		assertThat(rotated.tokenPair().accessToken().token()).isNotBlank();
	}

	@Test
	void rejectsReusedRefreshTokenWithoutRevokingFamily() {
		TokenService tokenService = tokenService();
		UserEntity user = user(1L);
		RefreshTokenEntity stored = RefreshTokenEntity.create(
				user,
				TokenService.sha256("refresh-token"),
				"family-id",
				Instant.now().plus(Duration.ofDays(7)));
		stored.markRotated(Instant.now());
		when(refreshTokenRepository.findByTokenHash(TokenService.sha256("refresh-token")))
				.thenReturn(Optional.of(stored));

		assertThatThrownBy(() -> tokenService.rotate("refresh-token"))
				.isInstanceOf(InvalidRefreshTokenException.class);
		assertThat(stored.getRevokedAt()).isNull();
	}

	@Test
	void rejectsExpiredRefreshToken() {
		TokenService tokenService = tokenService();
		UserEntity user = user(1L);
		RefreshTokenEntity stored = RefreshTokenEntity.create(
				user,
				TokenService.sha256("refresh-token"),
				"family-id",
				Instant.now().minusSeconds(1));
		when(refreshTokenRepository.findByTokenHash(TokenService.sha256("refresh-token")))
				.thenReturn(Optional.of(stored));

		assertThatThrownBy(() -> tokenService.rotate("refresh-token"))
				.isInstanceOf(InvalidRefreshTokenException.class);
	}

	private RefreshTokenEntity captureStoredRefreshToken() {
		org.mockito.Mockito.verify(refreshTokenRepository).save(refreshTokenCaptor.capture());
		return refreshTokenCaptor.getValue();
	}

	private TokenService tokenService() {
		JwtProperties properties = new JwtProperties();
		properties.setSecret("test-jwt-secret-key-for-discpedia-1234567890");
		properties.setAccessTokenTtl(Duration.ofMinutes(30));
		properties.setRefreshTokenTtl(Duration.ofDays(7));
		return new TokenService(properties, refreshTokenRepository);
	}

	private static UserEntity user(Long id) {
		UserEntity user = UserEntity.oauth(
				"google",
				"google-sub-1",
				"user@example.com",
				"Google User",
				"https://example.com/google.png");
		ReflectionTestUtils.setField(user, "id", id);
		return user;
	}
}
