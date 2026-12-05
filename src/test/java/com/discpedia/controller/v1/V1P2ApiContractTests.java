package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class V1P2ApiContractTests {

	private static final String STATUS = "[2학기 구현 범위: 구현 전]";

	@Autowired
	private MockMvc mockMvc;

	@ParameterizedTest
	@MethodSource("pendingEndpoints")
	void authenticatedRequestsReturnNotImplemented(Endpoint endpoint) throws Exception {
		var builder = request(HttpMethod.valueOf(endpoint.method()), endpoint.url())
				.with(jwt().jwt(jwt -> jwt.subject("1")));
		if (endpoint.hasBody()) {
			builder.contentType(MediaType.APPLICATION_JSON).content("{}");
		}

		mockMvc.perform(builder)
				.andExpect(status().isNotImplemented())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value(STATUS))
				.andExpect(jsonPath("$.data.status").value(501))
				.andExpect(jsonPath("$.data.errorCode").value("P2_NOT_IMPLEMENTED"))
				.andExpect(jsonPath("$.data.path").value(endpoint.url()));
	}

	@ParameterizedTest
	@MethodSource("endpoints")
	void anonymousRequestsRequireAuthentication(Endpoint endpoint) throws Exception {
		mockMvc.perform(request(HttpMethod.valueOf(endpoint.method()), endpoint.url())
						.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void openApiExposesImplementedAndPendingP2Operations() throws Exception {
		String document = mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		Map<String, Object> paths = JsonPath.read(document, "$.paths");
		for (Endpoint endpoint : endpoints().toList()) {
			String operationPath = "$.paths['" + endpoint.path() + "']." + endpoint.method().toLowerCase();
			String summary = JsonPath.read(document, operationPath + ".summary");
			Map<String, Object> responses = JsonPath.read(document, operationPath + ".responses");
			if (endpoint.implemented()) {
				assertThat(summary).doesNotStartWith(STATUS);
				assertThat(responses).doesNotContainKey("501");
			}
			else {
				assertThat(summary).startsWith(STATUS);
				assertThat(responses).containsKey("501");
			}
			assertThat(responses).containsKey(endpoint.successCode());
			Map<String, Object> successSchema = JsonPath.read(document,
					operationPath + ".responses['" + endpoint.successCode() + "'].content['application/json'].schema");
			assertThat(successSchema).containsKey("$ref");
			List<Map<String, Object>> security = JsonPath.read(document, operationPath + ".security");
			assertThat(security).anySatisfy(requirement -> assertThat(requirement).containsKey("bearerAuth"));
		}
		assertThat(paths.keySet()).noneMatch(path -> path.contains("rankings") || path.contains("medals")
				|| path.equals("/api/v1/users/{userId}/profile"));
		assertThat(document).contains("P2NotificationSettings", "P2CreatePriceAlertRequest", "P2ConcertRecordDetail");
		assertThat(document).doesNotContain("preorderReminderTimings");
	}

	static Stream<Endpoint> pendingEndpoints() {
		return endpoints().filter(endpoint -> !endpoint.implemented());
	}

	static Stream<Endpoint> endpoints() {
		return Stream.of(
				new Endpoint("GET", "/me/notification-settings", false, "200"),
				new Endpoint("PATCH", "/me/notification-settings", true, "200"),
				new Endpoint("POST", "/me/push-devices", true, "201"),
				new Endpoint("DELETE", "/me/push-devices/{deviceId}", false, "200"),
				new Endpoint("GET", "/notifications", false, "200"),
				new Endpoint("GET", "/notifications/unread-count", false, "200"),
				new Endpoint("PUT", "/notifications/{notificationId}/read", false, "200"),
				new Endpoint("PUT", "/notifications/read-all", false, "200"),
				new Endpoint("GET", "/albums/{albumId}/market-prices", false, "200"),
				new Endpoint("GET", "/me/price-alerts", false, "200"),
				new Endpoint("POST", "/albums/{albumId}/price-alerts", true, "201"),
				new Endpoint("PATCH", "/price-alerts/{priceAlertId}", true, "200"),
				new Endpoint("DELETE", "/price-alerts/{priceAlertId}", false, "200"),
				new Endpoint("GET", "/market/movers", false, "200"),
				new Endpoint("GET", "/concert-records", false, "200"),
				new Endpoint("POST", "/concert-records", true, "201"),
				new Endpoint("GET", "/concert-records/{concertRecordId}", false, "200"),
				new Endpoint("PATCH", "/concert-records/{concertRecordId}", true, "200"),
				new Endpoint("DELETE", "/concert-records/{concertRecordId}", false, "200"),
				new Endpoint("PUT", "/concert-records/{concertRecordId}/review", true, "200"),
				new Endpoint("DELETE", "/concert-records/{concertRecordId}/review", false, "200"),
				new Endpoint("PUT", "/concert-records/{concertRecordId}/setlist", true, "200"));
	}

	record Endpoint(String method, String relativePath, boolean hasBody, String successCode) {
		boolean implemented() {
			return relativePath.equals("/me/notification-settings") || relativePath.startsWith("/notifications")
					|| relativePath.startsWith("/me/push-devices")
					|| relativePath.equals("/albums/{albumId}/market-prices")
					|| (method.equals("GET") && relativePath.equals("/me/price-alerts"))
					|| (method.equals("POST") && relativePath.equals("/albums/{albumId}/price-alerts"))
					|| (method.equals("PATCH") && relativePath.equals("/price-alerts/{priceAlertId}"))
					|| (method.equals("DELETE") && relativePath.equals("/price-alerts/{priceAlertId}"))
					|| (method.equals("GET") && relativePath.equals("/market/movers"))
					|| relativePath.equals("/concert-records") && (method.equals("GET") || method.equals("POST"))
					|| relativePath.equals("/concert-records/{concertRecordId}")
							&& List.of("GET", "PATCH", "DELETE").contains(method)
					|| relativePath.equals("/concert-records/{concertRecordId}/review")
							&& List.of("PUT", "DELETE").contains(method);
		}

		String path() {
			return "/api/v1" + relativePath;
		}

		String url() {
			return path().replaceAll("\\{[^}]+}", "1");
		}
	}
}
