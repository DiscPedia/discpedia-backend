package com.discpedia.config;

import com.discpedia.dto.auth.AuthTokenResponse;
import com.discpedia.dto.auth.OAuthLoginResult;
import com.discpedia.service.auth.OAuthLoginService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class OAuth2JwtAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

	private final OAuthLoginService oauthLoginService;
	private final RefreshTokenCookieFactory refreshTokenCookieFactory;
	private final ObjectMapper objectMapper;

	@Override
	public void onAuthenticationSuccess(
			HttpServletRequest request,
			HttpServletResponse response,
			Authentication authentication) throws IOException, ServletException {
		OAuth2AuthenticationToken oauth = (OAuth2AuthenticationToken) authentication;
		OAuthLoginResult result;
		try {
			result = oauthLoginService.login(
					oauth.getAuthorizedClientRegistrationId(),
					oauth.getPrincipal());
		}
		catch (IllegalArgumentException ex) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
			return;
		}

		response.setStatus(HttpServletResponse.SC_OK);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.addHeader(
				HttpHeaders.SET_COOKIE,
				refreshTokenCookieFactory.create(result.tokenPair().refreshToken()).toString());
		objectMapper.writeValue(
				response.getOutputStream(),
				AuthTokenResponse.of(result.tokenPair().accessToken(), result.user()));
	}
}
