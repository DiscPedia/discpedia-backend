package com.discpedia.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.discpedia.config.JwtProperties;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class V1OAuthStateServiceTests {

	private final JwtProperties jwtProperties = jwtProperties();

	@Test
	void validatesGeneratedStateForProvider() {
		V1OAuthStateService service = new V1OAuthStateService(
				jwtProperties,
				Clock.fixed(Instant.parse("2026-05-05T00:00:00Z"), ZoneOffset.UTC));

		String state = service.create("kakao");

		assertThat(service.validate("kakao", state)).isTrue();
	}

	@Test
	void rejectsStateForDifferentProvider() {
		V1OAuthStateService service = new V1OAuthStateService(
				jwtProperties,
				Clock.fixed(Instant.parse("2026-05-05T00:00:00Z"), ZoneOffset.UTC));
		String state = service.create("kakao");

		assertThatThrownBy(() -> service.validate("google", state))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void rejectsExpiredState() {
		Clock issuedAt = Clock.fixed(Instant.parse("2026-05-05T00:00:00Z"), ZoneOffset.UTC);
		String state = new V1OAuthStateService(jwtProperties, issuedAt).create("kakao");
		V1OAuthStateService verifier = new V1OAuthStateService(
				jwtProperties,
				Clock.fixed(Instant.parse("2026-05-05T00:11:00Z"), ZoneOffset.UTC));

		assertThatThrownBy(() -> verifier.validate("kakao", state))
				.isInstanceOf(IllegalArgumentException.class);
	}

	private static JwtProperties jwtProperties() {
		JwtProperties properties = new JwtProperties();
		properties.setSecret("test-jwt-secret-key-for-discpedia-1234567890");
		return properties;
	}
}
