package com.discpedia.config;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "spotify")
public class SpotifyProperties {

	private String clientId;

	private String clientSecret;

	private String defaultMarket = "KR";

	private Duration timeout = Duration.ofSeconds(5);

	private String apiBaseUrl = "https://api.spotify.com/v1";

	private String tokenUrl = "https://accounts.spotify.com/api/token";
}
