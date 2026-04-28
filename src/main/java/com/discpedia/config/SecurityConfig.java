package com.discpedia.config;

import com.discpedia.service.JwtTokenService;
import com.discpedia.service.OAuthUserProfileService;
import java.util.Collection;
import java.util.List;
import org.springframework.boot.security.autoconfigure.web.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			OAuth2UserService<OAuth2UserRequest, OAuth2User> oauth2UserService,
			OAuth2UserService<OidcUserRequest, OidcUser> oidcUserService,
			OAuth2JwtAuthenticationSuccessHandler authenticationSuccessHandler) throws Exception {
		http
				.csrf(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers(PathRequest.toStaticResources().atCommonLocations()).permitAll()
						.requestMatchers(
								"/",
								"/login",
								"/oauth2/**",
								"/login/oauth2/**",
								"/swagger-ui.html",
								"/swagger-ui/**",
								"/v3/api-docs/**").permitAll()
						.anyRequest().authenticated())
				.oauth2Login(oauth2 -> oauth2
						.successHandler(authenticationSuccessHandler)
						.userInfoEndpoint(userInfo -> userInfo
								.userService(oauth2UserService)
								.oidcUserService(oidcUserService)))
				.oauth2ResourceServer(oauth2 -> oauth2
						.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
				.exceptionHandling(exception -> exception
						.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
				.logout(logout -> logout.logoutSuccessUrl("/"));

		return http.build();
	}

	@Bean
	JwtDecoder jwtDecoder(JwtTokenService tokenService) {
		return tokenService.jwtDecoder();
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

	@Bean
	OAuth2UserService<OidcUserRequest, OidcUser> oidcUserService(OAuthUserProfileService profileService) {
		return oidcUserService(profileService, new OidcUserService());
	}

	static OAuth2UserService<OidcUserRequest, OidcUser> oidcUserService(
			OAuthUserProfileService profileService,
			OAuth2UserService<OidcUserRequest, OidcUser> delegate) {
		return request -> {
			OidcUser oidcUser = delegate.loadUser(request);
			String registrationId = request.getClientRegistration().getRegistrationId();
			try {
				profileService.saveOrUpdate(registrationId, oidcUser);
			}
			catch (IllegalArgumentException ex) {
				throw new OAuth2AuthenticationException("Invalid " + registrationId + " user profile");
			}
			return oidcUser;
		};
	}

	private static Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter() {
		return jwt -> new JwtAuthenticationToken(jwt, authorities(jwt), jwt.getSubject());
	}

	private static Collection<GrantedAuthority> authorities(Jwt jwt) {
		List<String> roles = jwt.getClaimAsStringList("roles");
		if (roles == null) {
			return List.of();
		}
		return roles.stream()
				.map(role -> new SimpleGrantedAuthority("ROLE_" + role))
				.map(GrantedAuthority.class::cast)
				.toList();
	}
}
