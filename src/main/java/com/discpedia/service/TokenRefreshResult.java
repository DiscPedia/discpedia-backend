package com.discpedia.service;

import com.discpedia.entity.UserEntity;

public record TokenRefreshResult(
		TokenPair tokenPair,
		UserEntity user) {
}
