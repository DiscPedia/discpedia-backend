package com.discpedia.config;

import com.discpedia.controller.AuthTokenResponse;
import com.discpedia.entity.UserEntity;
import com.discpedia.service.AccessToken;
import com.discpedia.service.JwtTokenService;
import com.discpedia.service.OAuthUserProfileService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class OAuth2JwtAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

	private final OAuthUserProfileService profileService;
	private final JwtTokenService tokenService;
	private final ObjectMapper objectMapper;

	@Override
	public void onAuthenticationSuccess(
			HttpServletRequest request,
			HttpServletResponse response,
			Authentication authentication) throws IOException, ServletException {
		OAuth2AuthenticationToken oauth = (OAuth2AuthenticationToken) authentication;
		OAuth2User principal = oauth.getPrincipal();
		UserEntity user = profileService.saveOrUpdate(oauth.getAuthorizedClientRegistrationId(), principal);
		AccessToken accessToken = tokenService.issue(user);

		response.setStatus(HttpServletResponse.SC_OK);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		objectMapper.writeValue(response.getOutputStream(), AuthTokenResponse.of(accessToken, user));
	}
}
