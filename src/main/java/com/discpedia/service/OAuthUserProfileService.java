package com.discpedia.service;

import com.discpedia.entity.UserEntity;
import com.discpedia.repository.UserRepository;
import java.util.Map;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OAuthUserProfileService {

	private final UserRepository userRepository;

	public OAuthUserProfileService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional
	public UserEntity saveOrUpdate(String registrationId, OAuth2User oauth2User) {
		OAuthUserProfile profile = profile(registrationId, oauth2User);
		return userRepository.findByProviderAndProviderId(profile.provider(), profile.providerId())
				.map(user -> {
					user.updateProfile(profile.email(), profile.name(), profile.pictureUrl());
					return user;
				})
				.orElseGet(() -> userRepository.save(UserEntity.oauth(
						profile.provider(),
						profile.providerId(),
						profile.email(),
						profile.name(),
						profile.pictureUrl())));
	}

	private OAuthUserProfile profile(String registrationId, OAuth2User oauth2User) {
		if ("google".equals(registrationId)) {
			return googleProfile(oauth2User);
		}
		if ("kakao".equals(registrationId)) {
			return kakaoProfile(oauth2User);
		}
		throw new IllegalArgumentException("Unsupported OAuth provider: " + registrationId);
	}

	private static OAuthUserProfile googleProfile(OAuth2User oauth2User) {
		String providerId = attribute(oauth2User, "sub");
		if (providerId == null || providerId.isBlank()) {
			throw new IllegalArgumentException("Google profile is missing sub");
		}
		return new OAuthUserProfile(
				"google",
				providerId,
				attribute(oauth2User, "email"),
				attribute(oauth2User, "name"),
				attribute(oauth2User, "picture"));
	}

	private static OAuthUserProfile kakaoProfile(OAuth2User oauth2User) {
		String providerId = attribute(oauth2User, "id");
		if (providerId == null || providerId.isBlank()) {
			throw new IllegalArgumentException("Kakao profile is missing id");
		}
		return new OAuthUserProfile(
				"kakao",
				providerId,
				attribute(oauth2User, "kakao_account", "email"),
				attribute(oauth2User, "kakao_account", "profile", "nickname"),
				attribute(oauth2User, "kakao_account", "profile", "profile_image_url"));
	}

	private static String attribute(OAuth2User oauth2User, String... path) {
		Object value = oauth2User.getAttributes();
		for (String key : path) {
			if (!(value instanceof Map<?, ?> values)) {
				return null;
			}
			value = values.get(key);
		}
		if (value == null) {
			return null;
		}
		return value.toString();
	}
}
