package com.discpedia.service.ai;

import com.discpedia.exception.V1ApiException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
class RestAiModelClient implements AiModelClient {

	private final RestClient client;
	private final ObjectMapper mapper;
	private final String model;
	private final String apiKey;

	RestAiModelClient(@Qualifier("aiModelRestClient") RestClient client, ObjectMapper mapper,
			@Value("${app.ai.model:}") String model, @Value("${app.ai.api-key:}") String apiKey) {
		this.client = client;
		this.mapper = mapper;
		this.model = model.strip();
		this.apiKey = apiKey.strip();
	}

	@Override
	public JsonNode generate(String instructions, Object input) {
		if (model.isEmpty() || apiKey.isEmpty()) {
			throw new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_MODEL_NOT_CONFIGURED",
					"AI model is not configured");
		}

		long started = System.nanoTime();
		try {
			var request = Map.of(
					"model", model,
					"messages", List.of(Map.of("role", "system", "content", instructions),
							Map.of("role", "user", "content", mapper.writeValueAsString(input))),
					"response_format", Map.of("type", "json_object"),
					"max_completion_tokens", 2000,
					"store", false);
			JsonNode response = client.post()
					.uri("/chat/completions")
					.headers(headers -> headers.setBearerAuth(apiKey))
					.body(request)
					.retrieve()
					.body(JsonNode.class);
			var completion = parseCompletion(response);
			log.info("external_api_succeeded service=ai operation=chat_completion durationMs={}", elapsedMs(started));
			return completion;
		}
		catch (RestClientException ex) {
			String reason = "response_error";
			Integer status = null;
			if (ex instanceof RestClientResponseException response) {
				reason = "http_error";
				status = response.getStatusCode().value();
			}
			else if (ex.contains(HttpTimeoutException.class) || ex.contains(SocketTimeoutException.class)) {
				reason = "timeout";
			}
			else if (ex instanceof ResourceAccessException) {
				reason = "connection_error";
			}
			log.warn("external_api_failed service=ai operation=chat_completion reason={} upstreamStatus={} exception={} durationMs={}",
					reason, status, ex.getMostSpecificCause().getClass().getSimpleName(), elapsedMs(started));
			throw new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_MODEL_UNAVAILABLE", "AI model is unavailable");
		}
		catch (V1ApiException | JacksonException ex) {
			log.warn("external_api_failed service=ai operation=chat_completion reason=invalid_output exception={} durationMs={}",
					ex.getClass().getSimpleName(), elapsedMs(started));
			throw AiModelOutput.invalid();
		}
	}

	private static long elapsedMs(long started) {
		return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
	}

	private JsonNode parseCompletion(JsonNode response) {
		if (response == null) {
			throw AiModelOutput.invalid();
		}
		JsonNode choice = response.path("choices").path(0);
		JsonNode message = choice.path("message");
		JsonNode content = message.path("content");
		if (!"stop".equals(choice.path("finish_reason").asText())
				|| !content.isTextual() || !message.path("refusal").isMissingNode() && !message.path("refusal").isNull()) {
			throw AiModelOutput.invalid();
		}
		JsonNode output = mapper.readTree(content.asText());
		if (output == null || !output.isObject()) {
			throw AiModelOutput.invalid();
		}
		return output;
	}
}
