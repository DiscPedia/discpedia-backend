package com.discpedia.dto.auth;

public record TokenPair(
		AccessToken accessToken,
		RefreshToken refreshToken) {
}
