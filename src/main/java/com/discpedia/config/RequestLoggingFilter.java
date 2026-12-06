package com.discpedia.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

	public static final String REQUEST_ID_HEADER = "X-Request-Id";
	static final String REQUEST_ID_MDC_KEY = "requestId";

	private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);
	private static final SecureRandom RANDOM = new SecureRandom();
	private static final int RANDOM_BYTE_LENGTH = 3;
	private static final int MAX_REQUEST_ID_LENGTH = 64;

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String path = request.getRequestURI();
		return path.equals("/favicon.ico")
				|| path.startsWith("/css/")
				|| path.startsWith("/js/")
				|| path.startsWith("/images/")
				|| path.startsWith("/webjars/")
				|| path.startsWith("/swagger-ui")
				|| path.startsWith("/v3/api-docs");
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String requestId = requestId(request);
		long startedAt = System.nanoTime();
		MDC.put(REQUEST_ID_MDC_KEY, requestId);
		response.setHeader(REQUEST_ID_HEADER, requestId);
		try {
			filterChain.doFilter(request, response);
		}
		finally {
			long durationMs = (System.nanoTime() - startedAt) / 1_000_000;
			log.info(
					"http_request_completed user={} method={} path={} status={} durationMs={}",
					user(),
					request.getMethod(),
					request.getRequestURI(),
					response.getStatus(),
					durationMs);
			MDC.remove(REQUEST_ID_MDC_KEY);
		}
	}

	private static String requestId(HttpServletRequest request) {
		String header = request.getHeader(REQUEST_ID_HEADER);
		if (isSafeRequestId(header)) {
			return header;
		}
		byte[] bytes = new byte[RANDOM_BYTE_LENGTH];
		RANDOM.nextBytes(bytes);
		return "req-" + HexFormat.of().formatHex(bytes);
	}

	private static boolean isSafeRequestId(String requestId) {
		if (requestId == null || requestId.isBlank() || requestId.length() > MAX_REQUEST_ID_LENGTH) {
			return false;
		}
		for (int i = 0; i < requestId.length(); i++) {
			char ch = requestId.charAt(i);
			if (!Character.isLetterOrDigit(ch) && ch != '-' && ch != '_' && ch != '.') {
				return false;
			}
		}
		return true;
	}

	private static String user() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()) {
			return "anonymous";
		}
		if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
			return jwtAuthentication.getName();
		}
		return "authenticated";
	}
}
