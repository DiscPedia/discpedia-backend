package com.discpedia.config;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

	private String secret;

	private Duration accessTokenTtl = Duration.ofHours(1);

	private Duration refreshTokenTtl = Duration.ofDays(7);

	private String refreshCookieName = "refresh_token";

	private String refreshCookiePath = "/auth";

	private boolean refreshCookieSecure = false;

	private String refreshCookieSameSite = "Strict";
}
