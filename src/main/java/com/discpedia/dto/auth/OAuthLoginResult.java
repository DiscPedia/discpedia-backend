package com.discpedia.dto.auth;

import com.discpedia.entity.UserEntity;

public record OAuthLoginResult(
		TokenPair tokenPair,
		UserEntity user) {
}
