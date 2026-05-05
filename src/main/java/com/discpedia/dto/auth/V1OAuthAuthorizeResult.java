package com.discpedia.dto.auth;

public record V1OAuthAuthorizeResult(
		String provider,
		String authorizationUrl,
		String state,
		String redirectUri) {
}
