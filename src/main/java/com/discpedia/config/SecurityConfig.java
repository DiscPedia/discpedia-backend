package com.discpedia.config;

import com.discpedia.service.auth.TokenService;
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
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			OAuth2UserService<OAuth2UserRequest, OAuth2User> oauth2UserService,
			OAuth2UserService<OidcUserRequest, OidcUser> oidcUserService,
			CorsConfigurationSource corsConfigurationSource,
			OAuth2JwtAuthenticationSuccessHandler authenticationSuccessHandler) throws Exception {
		http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(cors -> cors.configurationSource(corsConfigurationSource))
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
								"/api/v1/auth/refresh",
								"/api/v1/auth/logout",
								"/api/v1/auth/oauth/*/authorize",
								"/api/v1/auth/oauth/*/login",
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
						.authenticationEntryPoint(new V1ApiAuthenticationEntryPoint()))
				.logout(logout -> logout.logoutSuccessUrl("/"));

		return http.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(CorsProperties corsProperties) {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(nonBlankValues(corsProperties.getAllowedOrigins()));
		configuration.setAllowedOriginPatterns(nonBlankValues(corsProperties.getAllowedOriginPatterns()));
		configuration.setAllowedMethods(nonBlankValues(corsProperties.getAllowedMethods()));
		configuration.setAllowedHeaders(nonBlankValues(corsProperties.getAllowedHeaders()));
		configuration.setExposedHeaders(nonBlankValues(corsProperties.getExposedHeaders()));
		configuration.setAllowCredentials(corsProperties.isAllowCredentials());
		configuration.setMaxAge(corsProperties.getMaxAge());

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}

	@Bean
	JwtDecoder jwtDecoder(TokenService tokenService) {
		return tokenService.jwtDecoder();
	}

	@Bean
	OAuth2UserService<OAuth2UserRequest, OAuth2User> oauth2UserService() {
		return new DefaultOAuth2UserService();
	}

	@Bean
	OAuth2UserService<OidcUserRequest, OidcUser> oidcUserService() {
		return new OidcUserService();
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

	private static List<String> nonBlankValues(List<String> values) {
		if (values == null) {
			return List.of();
		}
		return values.stream()
				.flatMap(value -> splitCommaSeparated(value).stream())
				.map(String::trim)
				.filter(value -> !value.isBlank())
				.toList();
	}

	private static List<String> splitCommaSeparated(String value) {
		if (value == null) {
			return List.of();
		}
		return List.of(value.split(","));
	}
}
