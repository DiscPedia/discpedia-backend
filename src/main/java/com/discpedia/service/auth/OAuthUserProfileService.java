package com.discpedia.service.auth;

import com.discpedia.dto.auth.OAuthUserProfile;
import java.util.Map;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

@Service
public class OAuthUserProfileService {

	public OAuthUserProfile extract(String registrationId, OAuth2User oauth2User) {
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
