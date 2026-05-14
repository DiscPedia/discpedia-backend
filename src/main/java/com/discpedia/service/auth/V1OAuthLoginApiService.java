package com.discpedia.service.auth;

import com.discpedia.dto.auth.OAuthLoginResult;
import com.discpedia.exception.V1ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class V1OAuthLoginApiService {

	private static final Logger log = LoggerFactory.getLogger(V1OAuthLoginApiService.class);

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
			log.warn("oauth_login_failed provider={} reason=invalid_state", provider);
			throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_OAUTH_STATE", "Invalid OAuth state");
		}
		ClientRegistration registration = authorizationService.clientRegistration(provider);
		String redirectUri = authorizationService.redirectUri(registration, request);
		try {
			OAuthLoginResult result = oauthLoginService.login(
					registration.getRegistrationId(),
					providerClient.fetchUser(registration, code, redirectUri));
			log.info("oauth_login_succeeded provider={} user={}", registration.getRegistrationId(), userId(result));
			return result;
		}
		catch (RuntimeException ex) {
			log.warn(
					"oauth_login_failed provider={} reason={}",
					registration.getRegistrationId(),
					ex.getClass().getSimpleName());
			throw ex;
		}
	}

	private static String userId(OAuthLoginResult result) {
		return result.user().getId() == null ? "unknown" : result.user().getId().toString();
	}
}
