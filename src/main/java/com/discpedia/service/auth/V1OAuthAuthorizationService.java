package com.discpedia.service.auth;

import com.discpedia.dto.auth.V1OAuthAuthorizeResult;
import com.discpedia.exception.V1ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class V1OAuthAuthorizationService {

	private final ClientRegistrationRepository clientRegistrationRepository;
	private final V1OAuthStateService stateService;

	public V1OAuthAuthorizationService(
			ClientRegistrationRepository clientRegistrationRepository,
			V1OAuthStateService stateService) {
		this.clientRegistrationRepository = clientRegistrationRepository;
		this.stateService = stateService;
	}

	public V1OAuthAuthorizeResult authorize(String provider, HttpServletRequest request) {
		ClientRegistration registration = clientRegistration(provider);
		String state = stateService.create(provider);
		String redirectUri = redirectUri(registration, request);
		String authorizationUrl = UriComponentsBuilder.fromUriString(
						registration.getProviderDetails().getAuthorizationUri())
				.queryParam("response_type", "code")
				.queryParam("client_id", registration.getClientId())
				.queryParam("redirect_uri", redirectUri)
				.queryParam("scope", String.join(" ", registration.getScopes()))
				.queryParam("state", state)
				.encode()
				.build()
				.toUriString();
		return new V1OAuthAuthorizeResult(provider.toLowerCase(), authorizationUrl, state, redirectUri);
	}

	ClientRegistration clientRegistration(String provider) {
		ClientRegistration registration = clientRegistrationRepository.findByRegistrationId(provider.toLowerCase());
		if (registration == null) {
			throw new V1ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_OAUTH_PROVIDER", "Unsupported OAuth provider");
		}
		return registration;
	}

	String redirectUri(ClientRegistration registration, HttpServletRequest request) {
		String baseUrl = ServletUriComponentsBuilder.fromRequestUri(request)
				.replacePath("")
				.replaceQuery(null)
				.build()
				.toUriString();
		return registration.getRedirectUri()
				.replace("{baseUrl}", baseUrl)
				.replace("{registrationId}", registration.getRegistrationId())
				.replace("{baseScheme}", request.getScheme())
				.replace("{baseHost}", request.getServerName())
				.replace("{basePort}", port(request))
				.replace("{basePath}", request.getContextPath());
	}

	private static String port(HttpServletRequest request) {
		int port = request.getServerPort();
		if (port == 80 || port == 443) {
			return "";
		}
		return ":" + port;
	}
}
