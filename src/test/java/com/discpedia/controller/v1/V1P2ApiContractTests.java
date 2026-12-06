package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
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
	@MethodSource("endpoints")
	void anonymousRequestsRequireAuthentication(Endpoint endpoint) throws Exception {
		mockMvc.perform(request(HttpMethod.valueOf(endpoint.method()), endpoint.url())
						.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void openApiExposesImplementedP2Operations() throws Exception {
		String document = mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		Map<String, Object> paths = JsonPath.read(document, "$.paths");
		for (Endpoint endpoint : endpoints().toList()) {
			String operationPath = "$.paths['" + endpoint.path() + "']." + endpoint.method().toLowerCase();
			String summary = JsonPath.read(document, operationPath + ".summary");
			Map<String, Object> responses = JsonPath.read(document, operationPath + ".responses");
			assertThat(summary).doesNotStartWith(STATUS);
			assertThat(responses).doesNotContainKey("501");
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
		String trackRequest = JsonPath.read(document, "$.components.schemas.P2SaveSetlistRequest.properties.tracks.items['$ref']");
		assertThat(trackRequest).isEqualTo("#/components/schemas/P2SetlistTrackRequest");
		Number requestArtistLength = JsonPath.read(document, "$.components.schemas.P2SetlistTrackRequest.properties.artistName.maxLength");
		Number responseArtistLength = JsonPath.read(document, "$.components.schemas.P2SetlistTrack.properties.artistName.maxLength");
		assertThat(requestArtistLength.intValue()).isEqualTo(100);
		assertThat(responseArtistLength.intValue()).isEqualTo(150);
	}

	static Stream<Endpoint> endpoints() {
		return Stream.of(
				new Endpoint("GET", "/me/notification-settings", "200"),
				new Endpoint("PATCH", "/me/notification-settings", "200"),
				new Endpoint("POST", "/me/push-devices", "201"),
				new Endpoint("DELETE", "/me/push-devices/{deviceId}", "200"),
				new Endpoint("GET", "/notifications", "200"),
				new Endpoint("GET", "/notifications/unread-count", "200"),
				new Endpoint("PUT", "/notifications/{notificationId}/read", "200"),
				new Endpoint("PUT", "/notifications/read-all", "200"),
				new Endpoint("GET", "/albums/{albumId}/market-prices", "200"),
				new Endpoint("GET", "/me/price-alerts", "200"),
				new Endpoint("POST", "/albums/{albumId}/price-alerts", "201"),
				new Endpoint("PATCH", "/price-alerts/{priceAlertId}", "200"),
				new Endpoint("DELETE", "/price-alerts/{priceAlertId}", "200"),
				new Endpoint("GET", "/market/movers", "200"),
				new Endpoint("GET", "/concert-records", "200"),
				new Endpoint("POST", "/concert-records", "201"),
				new Endpoint("GET", "/concert-records/{concertRecordId}", "200"),
				new Endpoint("PATCH", "/concert-records/{concertRecordId}", "200"),
				new Endpoint("DELETE", "/concert-records/{concertRecordId}", "200"),
				new Endpoint("PUT", "/concert-records/{concertRecordId}/review", "200"),
				new Endpoint("DELETE", "/concert-records/{concertRecordId}/review", "200"),
				new Endpoint("PUT", "/concert-records/{concertRecordId}/setlist", "200"));
	}

	record Endpoint(String method, String relativePath, String successCode) {
		String path() {
			return "/api/v1" + relativePath;
		}

		String url() {
			return path().replaceAll("\\{[^}]+}", "1");
		}
	}
}
