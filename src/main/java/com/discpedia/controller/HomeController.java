package com.discpedia.controller;

import com.discpedia.entity.UserEntity;
import com.discpedia.repository.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

	private final UserRepository userRepository;

	public HomeController(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@GetMapping("/")
	public String home(Authentication authentication, Model model) {
		model.addAttribute("authenticated", isAuthenticated(authentication));
		return "home";
	}

	@GetMapping("/me")
	public String me(Authentication authentication, Model model) {
		OAuth2AuthenticationToken oauth = (OAuth2AuthenticationToken) authentication;
		String registrationId = oauth.getAuthorizedClientRegistrationId();
		String providerId = oauth.getPrincipal().getName();
		UserEntity user = userRepository.findByProviderAndProviderId(registrationId, providerId)
				.orElseThrow(() -> new IllegalStateException(
						"Authenticated user not found: " + registrationId + ":" + providerId));
		model.addAttribute("name", user.getName());
		model.addAttribute("email", user.getEmail());
		model.addAttribute("pictureUrl", user.getPictureUrl());
		return "me";
	}

	private static boolean isAuthenticated(Authentication authentication) {
		return authentication != null
				&& authentication.isAuthenticated()
				&& !(authentication instanceof AnonymousAuthenticationToken);
	}
}