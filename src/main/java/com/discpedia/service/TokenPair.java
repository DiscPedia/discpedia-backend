package com.discpedia.service;

public record TokenPair(
		AccessToken accessToken,
		RefreshToken refreshToken) {
}
