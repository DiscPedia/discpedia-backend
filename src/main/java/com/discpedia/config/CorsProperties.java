package com.discpedia.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.cors")
public class CorsProperties {

	private List<String> allowedOrigins = new ArrayList<>();

	private List<String> allowedOriginPatterns = new ArrayList<>();

	private List<String> allowedMethods = new ArrayList<>(List.of(
			"GET",
			"POST",
			"PUT",
			"PATCH",
			"DELETE",
			"OPTIONS"));

	private List<String> allowedHeaders = new ArrayList<>(List.of(
			"Authorization",
			"Content-Type",
			"X-Requested-With",
			"Accept",
			"Origin"));

	private List<String> exposedHeaders = new ArrayList<>(List.of("Authorization"));

	private Duration maxAge = Duration.ofHours(1);

	private boolean allowCredentials = true;
}
