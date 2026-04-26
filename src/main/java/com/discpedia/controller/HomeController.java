package com.discpedia.controller;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

	@GetMapping("/")
	public String home(Authentication authentication, Model model) {
		model.addAttribute("authenticated", isAuthenticated(authentication));
		return "home";
	}

	@GetMapping("/me")
	public String me(Authentication authentication, Model model) {
		OAuth2User principal = (OAuth2User) authentication.getPrincipal();
		model.addAttribute("name", principal.getAttribute("name"));
		model.addAttribute("email", principal.getAttribute("email"));
		model.addAttribute("pictureUrl", principal.getAttribute("picture"));
		return "me";
	}

	private static boolean isAuthenticated(Authentication authentication) {
		return authentication != null
				&& authentication.isAuthenticated()
				&& !(authentication instanceof AnonymousAuthenticationToken);
	}
}
