package com.discpedia.service.ai;

import tools.jackson.databind.JsonNode;

public interface AiModelClient {

	JsonNode generate(String instructions, Object input);
}
