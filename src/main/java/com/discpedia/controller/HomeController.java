package com.discpedia.controller;

import com.discpedia.config.OAuth2JwtAuthenticationSuccessHandler;
import com.discpedia.dto.auth.AuthTokenResponse;
import com.discpedia.dto.auth.UserProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.SessionAttribute;

@Controller
@Tag(name = "Home", description = "API 상태와 내 프로필 API")
public class HomeController {

	@GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
	public String home(Authentication authentication, Model model) {
		model.addAttribute("authenticated", isAuthenticated(authentication));
		return "home";
	}

	@ResponseBody
	@GetMapping(value = "/", produces = MediaType.APPLICATION_JSON_VALUE)
	@Operation(summary = "API 상태", description = "서버 상태와 OAuth 로그인 시작 경로를 반환합니다.")
	public Map<String, String> homeApi() {
		return Map.of(
				"name", "discpedia",
				"status", "ok",
				"googleLoginUrl", "/oauth2/authorization/google",
				"kakaoLoginUrl", "/oauth2/authorization/kakao");
	}

	@GetMapping(value = "/me", produces = MediaType.TEXT_HTML_VALUE)
	public String mePage(
			@SessionAttribute(
					name = OAuth2JwtAuthenticationSuccessHandler.AUTH_RESPONSE_SESSION_ATTRIBUTE,
					required = false) AuthTokenResponse authTokenResponse,
			@AuthenticationPrincipal Jwt jwt,
			Model model) {
		if (authTokenResponse != null) {
			addAuthTokenResponse(model, authTokenResponse);
		}
		else if (jwt != null) {
			UserProfileResponse profile = UserProfileResponse.from(jwt);
			model.addAttribute("name", profile.name());
			model.addAttribute("email", profile.email());
			model.addAttribute("accessToken", jwt.getTokenValue());
			model.addAttribute("tokenType", "Bearer");
			model.addAttribute("expiresIn", null);
		}
		return "me";
	}

	@ResponseBody
	@GetMapping(value = "/me", produces = MediaType.APPLICATION_JSON_VALUE)
	@Operation(summary = "내 프로필 조회", description = "Bearer JWT에 담긴 사용자 프로필 정보를 반환합니다.")
	@SecurityRequirement(name = "bearerAuth")
	public UserProfileResponse meApi(@AuthenticationPrincipal Jwt jwt) {
		if (jwt == null) {
			throw new JwtRequiredException();
		}
		return UserProfileResponse.from(jwt);
	}

	private static void addAuthTokenResponse(Model model, AuthTokenResponse authTokenResponse) {
		AuthTokenResponse.OAuthUserResponse user = authTokenResponse.user();
		model.addAttribute("name", user.name());
		model.addAttribute("email", user.email());
		model.addAttribute("pictureUrl", user.pictureUrl());
		model.addAttribute("accessToken", authTokenResponse.accessToken().token());
		model.addAttribute("tokenType", authTokenResponse.accessToken().tokenType());
		model.addAttribute("expiresIn", authTokenResponse.accessToken().expiresIn());
	}

	private static boolean isAuthenticated(Authentication authentication) {
		return authentication != null
				&& authentication.isAuthenticated()
				&& !(authentication instanceof AnonymousAuthenticationToken);
	}

	@ResponseStatus(HttpStatus.UNAUTHORIZED)
	private static class JwtRequiredException extends RuntimeException {
	}
}
