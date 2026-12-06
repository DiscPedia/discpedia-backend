package com.discpedia.config;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "kopis")
public class KopisProperties {

	private String apiKey = "";
	private Duration timeout = Duration.ofSeconds(8);
}
