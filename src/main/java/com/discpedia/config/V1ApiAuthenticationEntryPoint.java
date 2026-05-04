package com.discpedia.config;

import com.discpedia.dto.v1.ApiErrorResponse;
import com.discpedia.dto.v1.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

class V1ApiAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
	private final AuthenticationEntryPoint defaultEntryPoint = new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED);

	@Override
	public void commence(
			HttpServletRequest request,
			HttpServletResponse response,
			AuthenticationException authException) throws IOException, ServletException {
		if (!request.getRequestURI().startsWith("/api/v1/")) {
			defaultEntryPoint.commence(request, response, authException);
			return;
		}

		HttpStatus status = HttpStatus.UNAUTHORIZED;
		ApiErrorResponse error = ApiErrorResponse.of(
				status.value(),
				status.getReasonPhrase(),
				"UNAUTHORIZED",
				request.getRequestURI());
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		objectMapper.writeValue(response.getOutputStream(), ApiResponse.error("Authentication required", error));
	}
}
