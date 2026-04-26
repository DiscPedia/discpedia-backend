package com.discpedia.config;

import com.discpedia.service.OAuthUserProfileService;
import org.springframework.boot.security.autoconfigure.web.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			OAuth2UserService<OAuth2UserRequest, OAuth2User> oauth2UserService) throws Exception {
		http
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers(PathRequest.toStaticResources().atCommonLocations()).permitAll()
						.requestMatchers("/", "/login").permitAll()
						.anyRequest().authenticated())
				.oauth2Login(oauth2 -> oauth2
						.defaultSuccessUrl("/me", true)
						.userInfoEndpoint(userInfo -> userInfo.userService(oauth2UserService)))
				.logout(logout -> logout.logoutSuccessUrl("/"));

		return http.build();
	}

	@Bean
	OAuth2UserService<OAuth2UserRequest, OAuth2User> oauth2UserService(OAuthUserProfileService profileService) {
		DefaultOAuth2UserService delegate = new DefaultOAuth2UserService();
		return request -> {
			OAuth2User oauth2User = delegate.loadUser(request);
			String registrationId = request.getClientRegistration().getRegistrationId();
			try {
				profileService.saveOrUpdate(registrationId, oauth2User);
			}
			catch (IllegalArgumentException ex) {
				throw new OAuth2AuthenticationException("Invalid " + registrationId + " user profile");
			}
			return oauth2User;
		};
	}
}
