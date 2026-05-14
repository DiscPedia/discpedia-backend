package com.discpedia.config;

import com.discpedia.dto.auth.AuthTokenResponse;
import com.discpedia.dto.auth.OAuthLoginResult;
import com.discpedia.service.auth.OAuthLoginService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@RequiredArgsConstructor
@Component
public class OAuth2JwtAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

	public static final String AUTH_RESPONSE_SESSION_ATTRIBUTE = "authTokenResponse";

	private static final Logger log = LoggerFactory.getLogger(OAuth2JwtAuthenticationSuccessHandler.class);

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
			log.warn("oauth2_login_failed provider={} reason=invalid_profile", oauth.getAuthorizedClientRegistrationId());
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
			return;
		}
		log.info("oauth2_login_succeeded provider={} user={}", oauth.getAuthorizedClientRegistrationId(), userId(result));

		response.addHeader(
				HttpHeaders.SET_COOKIE,
				refreshTokenCookieFactory.create(result.tokenPair().refreshToken()).toString());
		AuthTokenResponse authTokenResponse = AuthTokenResponse.of(result.tokenPair().accessToken(), result.user());
		if (acceptsHtml(request)) {
			request.getSession(true).setAttribute(AUTH_RESPONSE_SESSION_ATTRIBUTE, authTokenResponse);
			response.sendRedirect("/me");
			return;
		}
		response.setStatus(HttpServletResponse.SC_OK);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		objectMapper.writeValue(response.getOutputStream(), authTokenResponse);
	}

	private static boolean acceptsHtml(HttpServletRequest request) {
		String accept = request.getHeader(HttpHeaders.ACCEPT);
		return accept != null && accept.contains(MediaType.TEXT_HTML_VALUE);
	}

	private static String userId(OAuthLoginResult result) {
		return result.user().getId() == null ? "unknown" : result.user().getId().toString();
	}
}
