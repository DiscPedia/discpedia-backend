package com.discpedia.config;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "aladin")
public class AladinProperties {

	private String ttbKey;

	private MusicNewReleases musicNewReleases = new MusicNewReleases();

	private Albums albums = new Albums();

	private UsedMusic usedMusic = new UsedMusic();

	@Getter
	@Setter
	public static class MusicNewReleases {

		private String endpoint = "https://www.aladin.co.kr/ttb/api/ItemList.aspx";

		private String lookupEndpoint = "https://www.aladin.co.kr/ttb/api/ItemLookUp.aspx";

		private int maxResults = 50;

		private int maxItems = 1000;

		private Duration timeout = Duration.ofSeconds(5);
	}

	@Getter
	@Setter
	public static class Albums {

		private String searchEndpoint = "https://www.aladin.co.kr/ttb/api/ItemSearch.aspx";

		private String lookupEndpoint = "https://www.aladin.co.kr/ttb/api/ItemLookUp.aspx";
	}

	@Getter
	@Setter
	public static class UsedMusic {

		private String endpoint = "https://www.aladin.co.kr/ttb/api/ItemList.aspx";

		private String lookupEndpoint = "https://www.aladin.co.kr/ttb/api/ItemLookUp.aspx";

		private Duration timeout = Duration.ofSeconds(5);
	}
}
