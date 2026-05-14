package com.discpedia.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(title = "Discpedia API", version = "v1"))
@SecurityScheme(
		name = "bearerAuth",
		type = SecuritySchemeType.HTTP,
		scheme = "bearer",
		bearerFormat = "JWT")
public class OpenApiConfig {

	@Bean
	OpenApiCustomizer productionServerOpenApiCustomizer(OpenApiProperties openApiProperties) {
		return openApi -> {
			String serverUrl = openApiProperties.getServerUrl();
			if (serverUrl == null || serverUrl.isBlank()) {
				return;
			}
			openApi.setServers(List.of(new Server()
					.url(serverUrl.trim())
					.description("Production")));
		};
	}
}
