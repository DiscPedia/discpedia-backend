package com.discpedia.service.ai;

import com.discpedia.exception.V1ApiException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;

final class AiModelOutput {

	static final int MAX_CANDIDATES = 8;
	static final int MAX_ITEMS = 5;

	private AiModelOutput() {
	}

	static List<AiAlbumCandidate> candidates(JsonNode output) {
		return candidateArray(output.path("candidates"));
	}

	static List<AiAlbumCandidate> candidateArray(JsonNode node) {
		var candidates = new ArrayList<AiAlbumCandidate>();
		for (JsonNode candidate : array(node, MAX_CANDIDATES)) {
			candidates.add(new AiAlbumCandidate(text(candidate.path("title"), 200),
					text(candidate.path("artist"), 160), text(candidate.path("reason"), 400)));
		}
		return List.copyOf(candidates);
	}

	static List<String> strings(JsonNode node, int maxItems, int maxLength) {
		var strings = new ArrayList<String>();
		for (JsonNode item : array(node, maxItems)) {
			strings.add(text(item, maxLength));
		}
		return List.copyOf(strings);
	}

	private static JsonNode array(JsonNode node, int maxLength) {
		if (!node.isArray() || node.size() > maxLength) {
			throw invalid();
		}
		return node;
	}

	static String text(JsonNode node, int maxLength) {
		if (!node.isTextual()) {
			throw invalid();
		}
		String value = node.asText().strip();
		if (value.isEmpty() || value.length() > maxLength) {
			throw invalid();
		}
		return value;
	}

	static <T extends Enum<T>> T enumValue(Class<T> type, JsonNode value) {
		try {
			return Enum.valueOf(type, text(value, 32));
		}
		catch (IllegalArgumentException ex) {
			throw invalid();
		}
	}

	static int positiveInt(JsonNode value) {
		if (!value.isIntegralNumber() || !value.canConvertToInt() || value.asInt() <= 0) {
			throw invalid();
		}
		return value.asInt();
	}

	static V1ApiException invalid() {
		return new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_MODEL_INVALID_OUTPUT",
				"AI model returned an invalid response");
	}
}
