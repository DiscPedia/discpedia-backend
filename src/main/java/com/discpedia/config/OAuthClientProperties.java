package com.discpedia.config;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.oauth")
public class OAuthClientProperties {

	private String redirectBaseUrl;

	private List<String> redirectBaseUrls = new ArrayList<>();
}
