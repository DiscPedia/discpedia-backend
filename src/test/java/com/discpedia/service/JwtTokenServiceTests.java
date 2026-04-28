package com.discpedia.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.discpedia.config.JwtProperties;
import com.discpedia.entity.UserEntity;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

class JwtTokenServiceTests {

	@Test
	void issuesDecodableAccessTokenForUser() {
		JwtProperties properties = new JwtProperties();
		properties.setSecret("test-jwt-secret-key-for-discpedia-1234567890");
		properties.setAccessTokenTtl(Duration.ofMinutes(30));
		JwtTokenService tokenService = new JwtTokenService(properties);
		UserEntity user = UserEntity.oauth(
				"google",
				"google-sub-1",
				"user@example.com",
				"Google User",
				"https://example.com/google.png");

		AccessToken accessToken = tokenService.issue(user);
		JwtDecoder decoder = tokenService.jwtDecoder();
		Jwt jwt = decoder.decode(accessToken.token());

		assertThat(accessToken.tokenType()).isEqualTo("Bearer");
		assertThat(accessToken.expiresIn()).isEqualTo(1800);
		assertThat(jwt.getSubject()).isEqualTo("google:google-sub-1");
		assertThat(jwt.getClaimAsString("provider")).isEqualTo("google");
		assertThat(jwt.getClaimAsString("providerId")).isEqualTo("google-sub-1");
		assertThat(jwt.getClaimAsStringList("roles")).containsExactly("USER");
	}
}
