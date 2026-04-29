package com.discpedia.dto.auth;

public record OAuthUserProfile(
		String provider,
		String providerId,
		String email,
		String name,
		String pictureUrl) {
}
