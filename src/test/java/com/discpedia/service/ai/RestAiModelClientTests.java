package com.discpedia.service.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;

import com.discpedia.exception.V1ApiException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class RestAiModelClientTests {

	private final RestClient.Builder builder = RestClient.builder().baseUrl("https://example.com/v1");
	private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
	private final RestAiModelClient client = new RestAiModelClient(builder.build(), JsonMapper.builder().build(),
			"test-model", "test-token");

	@Test
	void readsJsonResponseAndRequestsBoundedUnstoredCompletion() {
		server.expect(requestTo("https://example.com/v1/chat/completions"))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(jsonPath("$.model").value("test-model"))
				.andExpect(jsonPath("$.response_format.type").value("json_object"))
				.andExpect(jsonPath("$.max_completion_tokens").value(2000))
				.andExpect(jsonPath("$.store").value(false))
				.andRespond(withSuccess("""
						{"choices":[{"finish_reason":"stop","message":{"content":"{\\"candidates\\":[]}"}}]}
						""", MediaType.APPLICATION_JSON));

		assertThat(client.generate("Return JSON", Map.of("text", "LP")).path("candidates").isArray()).isTrue();
		server.verify();
	}

	@Test
	void treatsTruncatedCompletionAsInvalidOutput() {
		server.expect(requestTo("https://example.com/v1/chat/completions"))
				.andRespond(withSuccess("""
						{"choices":[{"finish_reason":"length","message":{"content":"{}"}}]}
						""", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> client.generate("Return JSON", Map.of()))
				.isInstanceOfSatisfying(V1ApiException.class,
						error -> assertThat(error.getErrorCode()).isEqualTo("AI_MODEL_INVALID_OUTPUT"));
		server.verify();
	}

	@Test
	void returnsSanitizedErrorWhenProviderFails() {
		server.expect(requestTo("https://example.com/v1/chat/completions"))
				.andRespond(withTooManyRequests().body("unexpected provider details"));

		assertThatThrownBy(() -> client.generate("Return JSON", Map.of()))
				.isInstanceOfSatisfying(V1ApiException.class, error -> {
					assertThat(error.getErrorCode()).isEqualTo("AI_MODEL_UNAVAILABLE");
					assertThat(error.getMessage()).doesNotContain("unexpected provider details", "test-token");
				});
		server.verify();
	}
}
