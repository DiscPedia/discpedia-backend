package com.discpedia.service.auth;

import com.discpedia.exception.V1ApiException;
import java.util.List;
import java.util.Map;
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
		return token.toString();
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> userInfo(ClientRegistration registration, String accessToken) {
		Map<?, ?> response = restClient.get()
				.uri(registration.getProviderDetails().getUserInfoEndpoint().getUri())
				.headers(headers -> headers.setBearerAuth(accessToken))
				.retrieve()
				.body(Map.class);
		if (response == null) {
			throw new V1ApiException(HttpStatus.BAD_GATEWAY, "OAUTH_PROVIDER_ERROR", "OAuth provider profile is invalid");
		}
		return (Map<String, Object>) response;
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
}
