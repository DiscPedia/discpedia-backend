package com.discpedia.service.auth;

import com.discpedia.exception.V1ApiException;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@Component
public class RestClientV1OAuthProviderClient implements V1OAuthProviderClient {

	private static final Logger log = LoggerFactory.getLogger(RestClientV1OAuthProviderClient.class);

	private final RestClient restClient;

	public RestClientV1OAuthProviderClient() {
		this.restClient = RestClient.builder().build();
	}

	@Override
	public OAuth2User fetchUser(ClientRegistration registration, String code, String redirectUri) {
		String accessToken = accessToken(registration, code, redirectUri);
		Map<String, Object> attributes = userInfo(registration, accessToken);
		String userNameAttribute = registration.getProviderDetails()
				.getUserInfoEndpoint()
				.getUserNameAttributeName();
		if (userNameAttribute == null || userNameAttribute.isBlank() || !attributes.containsKey(userNameAttribute)) {
			throw new V1ApiException(HttpStatus.BAD_GATEWAY, "OAUTH_PROVIDER_ERROR", "OAuth provider profile is invalid");
		}
		return new DefaultOAuth2User(
				List.of(new SimpleGrantedAuthority("ROLE_USER")),
				attributes,
				userNameAttribute);
	}

	private String accessToken(ClientRegistration registration, String code, String redirectUri) {
		long startedAt = System.nanoTime();
		try {
			Map<?, ?> response = restClient.post()
					.uri(registration.getProviderDetails().getTokenUri())
					.contentType(MediaType.APPLICATION_FORM_URLENCODED)
					.body(tokenRequest(registration, code, redirectUri))
					.retrieve()
					.body(Map.class);
			Object token = response == null ? null : response.get("access_token");
			if (token == null) {
				throw new V1ApiException(HttpStatus.BAD_GATEWAY, "OAUTH_PROVIDER_ERROR", "OAuth token response is invalid");
			}
			log.info(
					"external_api_succeeded service=oauth_provider provider={} operation=token durationMs={}",
					registration.getRegistrationId(),
					durationMs(startedAt));
			return token.toString();
		}
		catch (RuntimeException ex) {
			log.warn(
					"external_api_failed service=oauth_provider provider={} operation=token durationMs={} error={}",
					registration.getRegistrationId(),
					durationMs(startedAt),
					ex.getClass().getSimpleName());
			throw ex;
		}
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> userInfo(ClientRegistration registration, String accessToken) {
		long startedAt = System.nanoTime();
		try {
			Map<?, ?> response = restClient.get()
					.uri(registration.getProviderDetails().getUserInfoEndpoint().getUri())
					.headers(headers -> headers.setBearerAuth(accessToken))
					.retrieve()
					.body(Map.class);
			if (response == null) {
				throw new V1ApiException(HttpStatus.BAD_GATEWAY, "OAUTH_PROVIDER_ERROR", "OAuth provider profile is invalid");
			}
			log.info(
					"external_api_succeeded service=oauth_provider provider={} operation=userinfo durationMs={}",
					registration.getRegistrationId(),
					durationMs(startedAt));
			return (Map<String, Object>) response;
		}
		catch (RuntimeException ex) {
			log.warn(
					"external_api_failed service=oauth_provider provider={} operation=userinfo durationMs={} error={}",
					registration.getRegistrationId(),
					durationMs(startedAt),
					ex.getClass().getSimpleName());
			throw ex;
		}
	}

	private static MultiValueMap<String, String> tokenRequest(
			ClientRegistration registration,
			String code,
			String redirectUri) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "authorization_code");
		form.add("code", code);
		form.add("redirect_uri", redirectUri);
		form.add("client_id", registration.getClientId());
		form.add("client_secret", registration.getClientSecret());
		return form;
	}

	private static long durationMs(long startedAt) {
		return (System.nanoTime() - startedAt) / 1_000_000;
	}
}
