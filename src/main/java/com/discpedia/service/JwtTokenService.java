package com.discpedia.service;

import com.discpedia.config.JwtProperties;
import com.discpedia.entity.UserEntity;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class JwtTokenService {

	private static final MacAlgorithm ALGORITHM = MacAlgorithm.HS256;
	private final JwtProperties properties;

	public AccessToken issue(UserEntity user) {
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

	public JwtEncoder jwtEncoder() {
		return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey()));
	}

	public JwtDecoder jwtDecoder() {
		return NimbusJwtDecoder.withSecretKey(secretKey()).macAlgorithm(ALGORITHM).build();
	}

	private SecretKey secretKey() {
		String secret = properties.getSecret();
		if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
			throw new IllegalStateException("JWT secret must be at least 32 bytes");
		}
		return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
	}

	private static String subject(UserEntity user) {
		if (user.getId() != null) {
			return user.getId().toString();
		}
		return user.getProvider() + ":" + user.getProviderId();
	}

	private static void addClaim(JwtClaimsSet.Builder claims, String name, Object value) {
		if (value != null) {
			claims.claim(name, value);
		}
	}
}
