package com.discpedia.service.auth;

import com.discpedia.dto.auth.OAuthLoginResult;
import com.discpedia.dto.auth.OAuthUserProfile;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class OAuthLoginService {

	private final OAuthUserProfileService profileService;
	private final UserRepository userRepository;
	private final TokenService tokenService;

	@Transactional
	public OAuthLoginResult login(String registrationId, OAuth2User oauth2User) {
		OAuthUserProfile profile = profileService.extract(registrationId, oauth2User);
		UserEntity user = userRepository.findByProviderAndProviderId(profile.provider(), profile.providerId())
				.map(existing -> {
					existing.updateProfile(profile.email(), profile.name(), profile.pictureUrl());
					return existing;
				})
				.orElseGet(() -> userRepository.save(UserEntity.oauth(
						profile.provider(),
						profile.providerId(),
						profile.email(),
						profile.name(),
						profile.pictureUrl())));
		return new OAuthLoginResult(tokenService.issue(user), user);
	}
}
