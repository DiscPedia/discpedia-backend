package com.discpedia.service;

import com.discpedia.entity.UserEntity;
import com.discpedia.repository.UserRepository;
import java.util.Map;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GoogleUserService {

	private final UserRepository userRepository;

	public GoogleUserService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional
	public UserEntity saveOrUpdate(OAuth2User oauth2User) {
		String providerId = attribute(oauth2User, "sub");
		if (providerId == null || providerId.isBlank()) {
			throw new IllegalArgumentException("Google profile is missing sub");
		}
		String email = attribute(oauth2User, "email");
		String name = attribute(oauth2User, "name");
		String pictureUrl = attribute(oauth2User, "picture");

		return userRepository.findByProviderAndProviderId("google", providerId)
				.map(user -> {
					user.updateProfile(email, name, pictureUrl);
					return user;
				})
				.orElseGet(() -> userRepository.save(UserEntity.google(providerId, email, name, pictureUrl)));
	}

	private static String attribute(OAuth2User oauth2User, String name) {
		Map<String, Object> attributes = oauth2User.getAttributes();
		Object value = attributes.get(name);
		if (value == null) {
			return null;
		}
		return value.toString();
	}
}
