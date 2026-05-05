package com.discpedia.service.auth;

import com.discpedia.dto.auth.OAuthLoginResult;
import com.discpedia.exception.V1ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class V1OAuthLoginApiService {

	private final V1OAuthAuthorizationService authorizationService;
	private final V1OAuthStateService stateService;
	private final V1OAuthProviderClient providerClient;
	private final OAuthLoginService oauthLoginService;

	public V1OAuthLoginApiService(
			V1OAuthAuthorizationService authorizationService,
			V1OAuthStateService stateService,
			V1OAuthProviderClient providerClient,
			OAuthLoginService oauthLoginService) {
		this.authorizationService = authorizationService;
		this.stateService = stateService;
		this.providerClient = providerClient;
		this.oauthLoginService = oauthLoginService;
	}

	@Transactional
	public OAuthLoginResult login(String provider, String code, String state, HttpServletRequest request) {
		try {
			stateService.validate(provider, state);
		}
		catch (IllegalArgumentException ex) {
			throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_OAUTH_STATE", "Invalid OAuth state");
		}
		ClientRegistration registration = authorizationService.clientRegistration(provider);
		String redirectUri = authorizationService.redirectUri(registration, request);
		return oauthLoginService.login(
				registration.getRegistrationId(),
				providerClient.fetchUser(registration, code, redirectUri));
	}
}
