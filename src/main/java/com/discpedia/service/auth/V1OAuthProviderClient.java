package com.discpedia.service.auth;

import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.user.OAuth2User;

public interface V1OAuthProviderClient {

	OAuth2User fetchUser(ClientRegistration registration, String code, String redirectUri);
}
