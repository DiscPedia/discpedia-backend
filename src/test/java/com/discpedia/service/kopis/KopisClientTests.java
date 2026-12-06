package com.discpedia.service.kopis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;

import com.discpedia.config.KopisProperties;
import com.discpedia.exception.V1ApiException;
import java.net.SocketTimeoutException;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class KopisClientTests {

	private static final LocalDate START = LocalDate.of(2026, 12, 6);
	private MockRestServiceServer server;
	private KopisClient client;
	private KopisProperties properties;

	@BeforeEach
	void setUp() {
		var builder = RestClient.builder().baseUrl("https://kopis.or.kr/openApi/restful");
		server = MockRestServiceServer.bindTo(builder).build();
		properties = new KopisProperties();
		properties.setApiKey("test-key");
		client = new KopisClient(builder.build(), properties);
	}

	@AfterEach
	void verifyRequests() {
		server.verify();
	}

	@Test
	void searchesPopularMusicWithEncodedKeywordAndParsesDatesAndPoster() {
		server.expect(queryParam("service", "test-key"))
				.andExpect(queryParam("stdate", "20261206"))
				.andExpect(queryParam("eddate", "20270105"))
				.andExpect(queryParam("shcate", "CCCD"))
				.andExpect(queryParam("cpage", "2"))
				.andExpect(queryParam("rows", "20"))
				.andExpect(request -> assertThat(request.getURI().getRawQuery())
						.contains("shprfnm=%ED%95%9C%EB%A1%9C%EB%A1%9C%20%26%20live"))
				.andRespond(withSuccess("""
						<dbs><db><mt20id>PF123</mt20id><prfnm><![CDATA[한로로 & live]]></prfnm>
						<prfpdfrom>2026.12.12</prfpdfrom><prfpdto>2026.12.13</prfpdto>
						<fcltynm>올림픽홀</fcltynm><poster>https://kopis.or.kr/poster.jpg</poster></db></dbs>
						""", MediaType.APPLICATION_XML));
		var items = client.search("한로로 & live", START, START.plusDays(30), 2, 20);
		assertThat(items).hasSize(1);
		assertThat(items.get(0).concertName()).isEqualTo("한로로 & live");
		assertThat(items.get(0).startDate()).isEqualTo(LocalDate.of(2026, 12, 12));
		assertThat(items.get(0).endDate()).isEqualTo(LocalDate.of(2026, 12, 13));
		assertThat(items.get(0).posterImageUrl()).isEqualTo("https://kopis.or.kr/poster.jpg");
	}

	@Test
	void acceptsEmptyAndNoDataResponsesAndMissingOptionalFields() {
		for (String xml : new String[]{"<dbs/>", "<dbs><db><returncode>04</returncode></db></dbs>"}) {
			server.expect(request -> {}).andRespond(withSuccess(xml, MediaType.APPLICATION_XML));
		}
		server.expect(request -> {}).andRespond(withSuccess(
				"<dbs><db><mt20id>PF123</mt20id><prfnm>공연</prfnm><poster> </poster></db></dbs>",
				MediaType.APPLICATION_XML));
		assertThat(client.search("", START, START, 1, 20)).isEmpty();
		assertThat(client.search("", START, START, 1, 20)).isEmpty();
		var item = client.search("", START, START, 1, 20).get(0);
		assertThat(item.startDate()).isNull();
		assertThat(item.venue()).isNull();
		assertThat(item.posterImageUrl()).isNull();
	}

	@Test
	void rejectsInvalidXmlErrorResponsesAndExternalEntities() {
		String[] responses = {
				"<html>error</html>", "<dbs>", "<dbs><db><returncode>02</returncode><errmsg>test-key</errmsg></db></dbs>",
				"<dbs><db><prfnm>공연</prfnm></db></dbs>",
				"<dbs><db><mt20id>PF1</mt20id><prfnm>공연</prfnm><prfpdfrom>2026.02.30</prfpdfrom></db></dbs>",
				"<!DOCTYPE dbs [<!ENTITY x SYSTEM 'file:///test'>]><dbs>&x;</dbs>"};
		for (String xml : responses) {
			server.expect(request -> {}).andRespond(withSuccess(xml, MediaType.APPLICATION_XML));
		}
		for (String ignored : responses) {
			assertThatThrownBy(() -> client.search("", START, START, 1, 20))
					.isInstanceOfSatisfying(V1ApiException.class, ex -> {
						assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
						assertThat(ex.getErrorCode()).isEqualTo("KOPIS_UNAVAILABLE");
						assertThat(ex.getMessage()).doesNotContain("test-key");
						assertThat(ex.getCause()).isNull();
					});
		}
	}

	@Test
	void mapsHttpErrorsAndTimeoutsWithoutExposingTheKey() {
		server.expect(request -> {}).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
		server.expect(request -> {}).andRespond(withException(new SocketTimeoutException("test-key")));
		for (int i = 0; i < 2; i++) {
			assertThatThrownBy(() -> client.search("", START, START, 1, 20))
					.isInstanceOfSatisfying(V1ApiException.class, ex -> {
						assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
						assertThat(ex.getMessage()).doesNotContain("test-key");
					});
		}
	}

	@Test
	void reportsMissingKeyWithoutCallingKopis() {
		properties.setApiKey("");
		assertThatThrownBy(() -> client.search("", START, START, 1, 20))
				.isInstanceOfSatisfying(V1ApiException.class, ex -> {
					assertThat(ex.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
					assertThat(ex.getErrorCode()).isEqualTo("KOPIS_NOT_CONFIGURED");
				});
	}
}
