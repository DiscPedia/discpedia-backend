package com.discpedia.service;

import com.discpedia.entity.UserEntity;

public record OAuthLoginResult(
		TokenPair tokenPair,
		UserEntity user) {
}
