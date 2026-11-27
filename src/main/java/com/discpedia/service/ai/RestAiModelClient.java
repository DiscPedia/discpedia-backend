package com.discpedia.service.ai;

import com.discpedia.exception.V1ApiException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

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
			return parseCompletion(response);
		}
		catch (RestClientException ex) {
			throw new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_MODEL_UNAVAILABLE", "AI model is unavailable");
		}
		catch (JacksonException ex) {
			throw AiModelOutput.invalid();
		}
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
