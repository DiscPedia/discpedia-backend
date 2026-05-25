package com.discpedia.service.auth;

import com.discpedia.config.OAuthClientProperties;
import com.discpedia.dto.auth.V1OAuthAuthorizeResult;
import com.discpedia.exception.V1ApiException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class V1OAuthAuthorizationService {

	private final ClientRegistrationRepository clientRegistrationRepository;
	private final V1OAuthStateService stateService;
	private final OAuthClientProperties oauthClientProperties;

	public V1OAuthAuthorizationService(
			ClientRegistrationRepository clientRegistrationRepository,
			V1OAuthStateService stateService,
			OAuthClientProperties oauthClientProperties) {
		this.clientRegistrationRepository = clientRegistrationRepository;
		this.stateService = stateService;
		this.oauthClientProperties = oauthClientProperties;
	}

	public V1OAuthAuthorizeResult authorize(String provider, HttpServletRequest request) {
		ClientRegistration registration = clientRegistration(provider);
		String state = stateService.create(provider);
		String redirectUri = redirectUri(registration, request);
		String authorizationUrl = UriComponentsBuilder.fromUriString(
						registration.getProviderDetails().getAuthorizationUri())
				.queryParam("response_type", "code")
				.queryParam("client_id", registration.getClientId())
				.queryParam("redirect_uri", redirectUri)
				.queryParam("scope", String.join(" ", registration.getScopes()))
				.queryParam("state", state)
				.encode()
				.build()
				.toUriString();
		return new V1OAuthAuthorizeResult(provider.toLowerCase(), authorizationUrl, state, redirectUri);
	}

	ClientRegistration clientRegistration(String provider) {
		ClientRegistration registration = clientRegistrationRepository.findByRegistrationId(provider.toLowerCase());
		if (registration == null) {
			throw new V1ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_OAUTH_PROVIDER", "Unsupported OAuth provider");
		}
		return registration;
	}

	String redirectUri(ClientRegistration registration, HttpServletRequest request) {
		String requestBaseUrl = ServletUriComponentsBuilder.fromRequestUri(request)
				.replacePath("")
				.replaceQuery(null)
				.build()
				.toUriString();
		String baseUrl = redirectBaseUrl(request, requestBaseUrl);
		return registration.getRedirectUri()
				.replace("{baseUrl}", baseUrl)
				.replace("{action}", "login")
				.replace("{registrationId}", registration.getRegistrationId())
				.replace("{baseScheme}", request.getScheme())
				.replace("{baseHost}", request.getServerName())
				.replace("{basePort}", port(request))
				.replace("{basePath}", request.getContextPath());
	}

	private String redirectBaseUrl(HttpServletRequest request, String requestBaseUrl) {
		List<String> configuredBaseUrls = configuredRedirectBaseUrls();
		if (configuredBaseUrls.isEmpty()) {
			return requestBaseUrl;
		}
		String origin = normalizeBaseUrl(request.getHeader(HttpHeaders.ORIGIN));
		if (!origin.isBlank() && configuredBaseUrls.contains(origin)) {
			return origin;
		}
		return configuredBaseUrls.get(0);
	}

	private List<String> configuredRedirectBaseUrls() {
		return concat(oauthClientProperties.getRedirectBaseUrls(), oauthClientProperties.getRedirectBaseUrl())
				.stream()
				.flatMap(value -> splitCommaSeparated(value).stream())
				.map(V1OAuthAuthorizationService::normalizeBaseUrl)
				.filter(value -> !value.isBlank())
				.distinct()
				.toList();
	}

	private static List<String> concat(List<String> values, String value) {
		List<String> safeValues = values == null ? List.of() : values;
		if (value == null) {
			return safeValues;
		}
		return Stream.concat(safeValues.stream(), Stream.of(value))
				.toList();
	}

	private static List<String> splitCommaSeparated(String value) {
		if (value == null) {
			return List.of();
		}
		return List.of(value.split(","));
	}

	private static String normalizeBaseUrl(String value) {
		if (value == null || value.isBlank()) {
			return "";
		}
		return value.strip().replaceAll("/+$", "");
	}

	private static String port(HttpServletRequest request) {
		int port = request.getServerPort();
		if (port == 80 || port == 443) {
			return "";
		}
		return ":" + port;
	}
}
