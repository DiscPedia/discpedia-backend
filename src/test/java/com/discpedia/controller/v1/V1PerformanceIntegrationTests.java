package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.exception.V1ApiException;
import com.discpedia.service.kopis.KopisClient;
import com.jayway.jsonpath.JsonPath;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class V1PerformanceIntegrationTests {

	private static final String BASE = "/api/v1/performances";
	private static final LocalDate TODAY = LocalDate.of(2026, 12, 6);

	@Autowired
	private MockMvc mvc;
	@MockitoBean
	private KopisClient kopis;
	@MockitoBean
	private Clock clock;

	@BeforeEach
	void setUp() {
		when(clock.instant()).thenReturn(Instant.parse("2026-12-05T16:00:00Z"));
	}

	@Test
	void listsUsingKoreanDateDefaultsAndWrapsTheResponse() throws Exception {
		when(kopis.search("", TODAY, TODAY.plusDays(30), 1, 20)).thenReturn(List.of(performance()));
		mvc.perform(get(BASE).with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].kopisId").value("PF123"))
				.andExpect(jsonPath("$.data.items[0].startDate").value("2026-12-12"))
				.andExpect(jsonPath("$.data.page").value(0))
				.andExpect(jsonPath("$.data.size").value(20))
				.andExpect(jsonPath("$.data.hasNext").value(false));
		verify(kopis).search("", TODAY, TODAY.plusDays(30), 1, 20);
	}

	@Test
	void searchesPastPerformancesAndChecksTheNextPageWithTheSameSize() throws Exception {
		LocalDate start = LocalDate.of(2026, 5, 1);
		LocalDate end = LocalDate.of(2026, 5, 31);
		when(kopis.search("한로로", start, end, 3, 1)).thenReturn(List.of(performance()));
		when(kopis.search("한로로", start, end, 4, 1)).thenReturn(List.of(performance()));
		mvc.perform(get(BASE).with(jwt()).param("q", " 한로로 ").param("startDate", start.toString())
						.param("endDate", end.toString()).param("page", "2").param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.hasNext").value(true));
		when(kopis.search("한로로", start, end, 4, 1)).thenReturn(List.of());
		mvc.perform(get(BASE).with(jwt()).param("q", "한로로").param("startDate", start.toString())
						.param("endDate", end.toString()).param("page", "2").param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.hasNext").value(false));
	}

	@Test
	void returnsEmptyResultsAndValidatesInputsBeforeCallingKopis() throws Exception {
		for (String query : List.of("?page=-1", "?page=999", "?size=0", "?size=51",
				"?startDate=2026-12-06&endDate=2027-01-06", "?startDate=2026-12-06&endDate=2026-12-05",
				"?startDate=2026-02-30", "?q=" + "가".repeat(101))) {
			mvc.perform(get(BASE + query).with(jwt())).andExpect(status().isBadRequest());
		}
		verifyNoInteractions(kopis);
		when(kopis.search("", TODAY, TODAY.plusDays(30), 1, 20)).thenReturn(List.of());
		mvc.perform(get(BASE).with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items").isEmpty())
				.andExpect(jsonPath("$.data.hasNext").value(false));
	}

	@Test
	void requiresAuthenticationAndPreservesUpstreamErrorCodes() throws Exception {
		mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
		verifyNoInteractions(kopis);
		when(kopis.search("", TODAY, TODAY.plusDays(30), 1, 20))
				.thenThrow(new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "KOPIS_NOT_CONFIGURED", "KOPIS API key is not configured"),
						new V1ApiException(HttpStatus.BAD_GATEWAY, "KOPIS_UNAVAILABLE", "KOPIS performances are unavailable"));
		mvc.perform(get(BASE).with(jwt()))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.data.errorCode").value("KOPIS_NOT_CONFIGURED"));
		mvc.perform(get(BASE).with(jwt()))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.data.errorCode").value("KOPIS_UNAVAILABLE"));
	}

	@Test
	void stopsAtTheLastSupportedPageAndRejectsDatesOutsideFourDigitYears() throws Exception {
		mvc.perform(get(BASE).with(jwt()).param("startDate", "+999999999-12-31")).andExpect(status().isBadRequest());
		mvc.perform(get(BASE).with(jwt()).param("startDate", "9999-12-31")).andExpect(status().isBadRequest());
		verifyNoInteractions(kopis);
		when(kopis.search("", TODAY, TODAY.plusDays(30), 999, 1)).thenReturn(List.of(performance()));
		mvc.perform(get(BASE).with(jwt()).param("page", "998").param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.hasNext").value(false));
		verify(kopis).search("", TODAY, TODAY.plusDays(30), 999, 1);
		verifyNoMoreInteractions(kopis);
	}

	@Test
	void returnsSelectedPerformanceForTheRegistrationForm() throws Exception {
		when(kopis.detail("PF123")).thenReturn(new KopisClient.PerformanceDetail(performance(),
				"한로로, 잔나비", "토요일(17:00, 20:00)"));
		mvc.perform(get(BASE + "/PF123").with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.kopisId").value("PF123"))
				.andExpect(jsonPath("$.data.concertName").value("한로로 공연"))
				.andExpect(jsonPath("$.data.startDate").value("2026-12-12"))
				.andExpect(jsonPath("$.data.venue").value("올림픽홀"))
				.andExpect(jsonPath("$.data.posterImageUrl").value("https://kopis.or.kr/poster.jpg"))
				.andExpect(jsonPath("$.data.cast").value("한로로, 잔나비"))
				.andExpect(jsonPath("$.data.schedule").value("토요일(17:00, 20:00)"))
				.andExpect(jsonPath("$.data.artistId").doesNotExist())
				.andExpect(jsonPath("$.data.concertDate").doesNotExist())
				.andExpect(jsonPath("$.data.startTime").doesNotExist());
	}

	@Test
	void requiresAuthenticationAndRejectsInvalidPerformanceIds() throws Exception {
		mvc.perform(get(BASE + "/PF123")).andExpect(status().isUnauthorized());
		for (String id : List.of("invalid", "PF", "FC123", "pf123", "PF123?query")) {
			mvc.perform(get(BASE + "/{kopisId}", id).with(jwt())).andExpect(status().isBadRequest());
		}
		verifyNoInteractions(kopis);
	}

	@Test
	void preservesDetailNotFoundAndExternalFailureCodes() throws Exception {
		when(kopis.detail("PF123")).thenThrow(
				new V1ApiException(HttpStatus.NOT_FOUND, "PERFORMANCE_NOT_FOUND", "Performance not found"),
				new V1ApiException(HttpStatus.BAD_GATEWAY, "KOPIS_UNAVAILABLE", "KOPIS performances are unavailable"),
				new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "KOPIS_NOT_CONFIGURED", "KOPIS API key is not configured"));
		mvc.perform(get(BASE + "/PF123").with(jwt()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.data.errorCode").value("PERFORMANCE_NOT_FOUND"));
		mvc.perform(get(BASE + "/PF123").with(jwt()))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.data.errorCode").value("KOPIS_UNAVAILABLE"));
		mvc.perform(get(BASE + "/PF123").with(jwt()))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.data.errorCode").value("KOPIS_NOT_CONFIGURED"));
	}

	@Test
	void exposesListAndPosterContractInOpenApi() throws Exception {
		String json = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		List<?> security = JsonPath.read(json, "$.paths['/api/v1/performances'].get.security");
		assertThat(security).isNotEmpty();
		String posterType = JsonPath.read(json, "$.components.schemas.Performance.properties.posterImageUrl.format");
		assertThat(posterType).isEqualTo("uri");
		String detailSchema = JsonPath.read(json,
				"$.paths['/api/v1/performances/{kopisId}'].get.responses['200'].content['application/json'].schema['$ref']");
		assertThat(detailSchema).isNotBlank();
		String castDescription = JsonPath.read(json, "$.components.schemas.PerformanceDetail.properties.cast.description");
		assertThat(castDescription).contains("원문");
		String idPattern = JsonPath.read(json,
				"$.paths['/api/v1/performances/{kopisId}'].get.parameters[0].schema.pattern");
		assertThat(idPattern).isEqualTo("^PF[0-9]+$");
	}

	private static KopisClient.Performance performance() {
		return new KopisClient.Performance("PF123", "한로로 공연", LocalDate.of(2026, 12, 12),
				LocalDate.of(2026, 12, 13), "올림픽홀", "https://kopis.or.kr/poster.jpg");
	}
}
