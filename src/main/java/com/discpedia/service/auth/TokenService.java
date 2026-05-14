package com.discpedia.service.auth;

import com.discpedia.config.JwtProperties;
import com.discpedia.dto.auth.AccessToken;
import com.discpedia.dto.auth.RefreshToken;
import com.discpedia.dto.auth.TokenPair;
import com.discpedia.dto.auth.TokenRefreshResult;
import com.discpedia.entity.RefreshTokenEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.InvalidRefreshTokenException;
import com.discpedia.repository.RefreshTokenRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class TokenService {

	private static final Logger log = LoggerFactory.getLogger(TokenService.class);
	private static final MacAlgorithm ALGORITHM = MacAlgorithm.HS256;
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private final JwtProperties properties;
	private final RefreshTokenRepository refreshTokenRepository;

	@Transactional
	public TokenPair issue(UserEntity user) {
		return issue(user, UUID.randomUUID().toString());
	}

	@Transactional
	public TokenRefreshResult rotate(String refreshToken) {
		Instant now = Instant.now();
		RefreshTokenEntity current = refreshTokenRepository.findByTokenHash(sha256(refreshToken))
				.filter(token -> token.isActive(now))
				.orElseThrow(() -> {
					log.warn("refresh_token_rotate_failed reason=invalid");
					return new InvalidRefreshTokenException();
				});
		UserEntity user = current.getUser();
		user.getProvider();
		current.markRotated(now);
		TokenPair tokenPair = issue(user, current.getFamilyId());
		log.info("refresh_token_rotated user={}", userId(user));
		return new TokenRefreshResult(tokenPair, user);
	}

	@Transactional
	public void logout(String refreshToken) {
		refreshTokenRepository.findByTokenHash(sha256(refreshToken))
				.filter(token -> token.getRevokedAt() == null)
				.ifPresent(token -> {
					token.revoke(Instant.now());
					log.info("refresh_token_revoked user={}", userId(token.getUser()));
				});
	}

	public JwtDecoder jwtDecoder() {
		return NimbusJwtDecoder.withSecretKey(secretKey()).macAlgorithm(ALGORITHM).build();
	}

	private TokenPair issue(UserEntity user, String familyId) {
		String rawRefreshToken = randomToken();
		Instant refreshExpiresAt = Instant.now().plus(properties.getRefreshTokenTtl());
		refreshTokenRepository.save(RefreshTokenEntity.create(
				user,
				sha256(rawRefreshToken),
				familyId,
				refreshExpiresAt));
		log.info("token_pair_issued user={}", userId(user));
		return new TokenPair(
				issueAccessToken(user),
				new RefreshToken(rawRefreshToken, properties.getRefreshTokenTtl().toSeconds()));
	}

	private AccessToken issueAccessToken(UserEntity user) {
		Instant issuedAt = Instant.now();
		Instant expiresAt = issuedAt.plus(properties.getAccessTokenTtl());
		JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
				.subject(subject(user))
				.issuedAt(issuedAt)
				.expiresAt(expiresAt)
				.claim("provider", user.getProvider())
				.claim("providerId", user.getProviderId())
				.claim("roles", List.of("USER"));
		addClaim(claims, "userId", user.getId());
		addClaim(claims, "email", user.getEmail());
		addClaim(claims, "name", user.getName());
		String token = jwtEncoder().encode(JwtEncoderParameters.from(JwsHeader.with(ALGORITHM).build(), claims.build()))
				.getTokenValue();
		return new AccessToken(token, "Bearer", properties.getAccessTokenTtl().toSeconds());
	}

	private JwtEncoder jwtEncoder() {
		return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey()));
	}

	private SecretKey secretKey() {
		String secret = properties.getSecret();
		if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
			throw new IllegalStateException("JWT secret must be at least 32 bytes");
		}
		return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
	}

	private static String randomToken() {
		byte[] bytes = new byte[32];
		SECURE_RANDOM.nextBytes(bytes);
		return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	static String sha256(String token) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
					.digest(token.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 is not available", ex);
		}
	}

	private static String subject(UserEntity user) {
		if (user.getId() == null) {
			throw new IllegalArgumentException("JWT subject requires persisted user id");
		}
		return user.getId().toString();
	}

	private static void addClaim(JwtClaimsSet.Builder claims, String name, Object value) {
		if (value != null) {
			claims.claim(name, value);
		}
	}

	private static String userId(UserEntity user) {
		return user.getId() == null ? "unknown" : user.getId().toString();
	}
}
