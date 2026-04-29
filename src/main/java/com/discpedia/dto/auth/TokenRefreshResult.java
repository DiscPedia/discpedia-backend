package com.discpedia.dto.auth;

import com.discpedia.entity.UserEntity;

public record TokenRefreshResult(
		TokenPair tokenPair,
		UserEntity user) {
}
