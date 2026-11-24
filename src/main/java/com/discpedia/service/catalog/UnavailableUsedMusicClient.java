package com.discpedia.service.catalog;

import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.exception.V1ApiException;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "yes24", matchIfMissing = true)
class UnavailableUsedMusicClient implements AladinUsedMusicClient {

	@Override
	public boolean isUnavailable() {
		return true;
	}

	@Override
	public AladinUsedMusicResponse fetchLatestUsedMusic(int start, int maxResults, Integer categoryId) {
		throw new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "USED_MARKET_UNAVAILABLE",
				"Live used music listings are unavailable");
	}

	@Override
	public AladinUsedMusicResponse fetchUsedMusicDetail(long albumId) {
		return new AladinUsedMusicResponse(0, 0, 0, List.of());
	}
}
