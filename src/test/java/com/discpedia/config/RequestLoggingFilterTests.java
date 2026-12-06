package com.discpedia.config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@ExtendWith(OutputCaptureExtension.class)
class RequestLoggingFilterTests {

	private final RequestLoggingFilter filter = new RequestLoggingFilter();

	@AfterEach
	void tearDown() {
		SecurityContextHolder.clearContext();
		MDC.clear();
	}

	@Test
	void logsRequestWithSafeRequestIdAndAnonymousUser(CapturedOutput output) throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/me");
		request.setQueryString("access_token=secret");
		request.addHeader(RequestLoggingFilter.REQUEST_ID_HEADER, "req-8f3a91");
		request.addHeader("Authorization", "Bearer secret-token");
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, (servletRequest, servletResponse) -> {
			assertThat(MDC.get(RequestLoggingFilter.REQUEST_ID_MDC_KEY)).isEqualTo("req-8f3a91");
			((HttpServletResponse) servletResponse).setStatus(HttpServletResponse.SC_NO_CONTENT);
		});

		assertThat(response.getHeader(RequestLoggingFilter.REQUEST_ID_HEADER)).isEqualTo("req-8f3a91");
		assertThat(output).contains("http_request_completed user=anonymous method=GET path=/api/v1/me status=204 durationMs=");
		assertThat(output).doesNotContain("access_token=secret");
		assertThat(output).doesNotContain("secret-token");
		assertThat(MDC.get(RequestLoggingFilter.REQUEST_ID_MDC_KEY)).isNull();
	}

	@Test
	void logsJwtSubjectAsUser(CapturedOutput output) throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/logout");
		request.addHeader(RequestLoggingFilter.REQUEST_ID_HEADER, "req-fixed");
		MockHttpServletResponse response = new MockHttpServletResponse();
		Jwt jwt = new Jwt(
				"access-token",
				Instant.now(),
				Instant.now().plusSeconds(60),
				Map.of("alg", "none"),
				Map.of("sub", "12345"));
		SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));

		filter.doFilter(request, response, new MockFilterChain());

		assertThat(output).contains("http_request_completed user=12345 method=POST path=/api/v1/auth/logout status=200 durationMs=");
		assertThat(output).doesNotContain("access-token");
	}

	@Test
	void replacesUnsafeRequestId() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/me");
		request.addHeader(RequestLoggingFilter.REQUEST_ID_HEADER, "bad id with spaces");
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, new MockFilterChain());

		assertThat(response.getHeader(RequestLoggingFilter.REQUEST_ID_HEADER)).matches("req-[0-9a-f]{6}");
	}
}
