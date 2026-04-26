package com.discpedia.service;

public record OAuthUserProfile(
		String provider,
		String providerId,
		String email,
		String name,
		String pictureUrl) {
}
