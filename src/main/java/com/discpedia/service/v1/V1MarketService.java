package com.discpedia.service.v1;

import com.discpedia.dto.aladin.AladinUsedMusicItem;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumDetailResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumResponse;
import com.discpedia.exception.V1ApiException;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class V1MarketService {

	private final AladinUsedMusicClient aladinUsedMusicClient;

	public PageResponse<MarketAlbumResponse> marketAlbums(int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 50);
		AladinUsedMusicResponse response = aladinUsedMusicClient.fetchLatestUsedMusic(safePage + 1, safeSize);
		List<MarketAlbumResponse> items = latestUsedMarketAlbums(response);
		long totalItems = response == null || response.totalResults() == null ? 0 : response.totalResults();
		int totalPages = totalItems == 0 ? 0 : (int) Math.ceil((double) totalItems / safeSize);
		return new PageResponse<>(
				items,
				safePage,
				safeSize,
				totalItems,
				totalPages,
				safePage + 1 < totalPages);
	}

	public List<MarketAlbumResponse> latestUsedMarketAlbums(int limit) {
		int safeLimit = Math.min(Math.max(limit, 1), 50);
		return latestUsedMarketAlbums(aladinUsedMusicClient.fetchLatestUsedMusic(1, safeLimit));
	}

	public MarketAlbumDetailResponse marketAlbum(long aladinItemId) {
		AladinUsedMusicResponse response = aladinUsedMusicClient.fetchUsedMusicDetail(aladinItemId);
		AladinUsedMusicItem item = response == null || response.items().isEmpty()
				? null
				: response.items().get(0);
		if (item == null) {
			throw new V1ApiException(HttpStatus.NOT_FOUND, "MARKET_ALBUM_NOT_FOUND", "Market album not found");
		}
		return toMarketAlbumDetail(item);
	}

	private static List<MarketAlbumResponse> latestUsedMarketAlbums(AladinUsedMusicResponse response) {
		return response == null
				? List.of()
				: response.items().stream().map(V1MarketService::toMarketAlbum).toList();
	}

	private static MarketAlbumResponse toMarketAlbum(AladinUsedMusicItem item) {
		return new MarketAlbumResponse(
				item.itemId(),
				normalizeTitle(item.title()),
				nullToEmpty(item.author()),
				mediaType(item),
				nullToZero(item.priceSales()),
				nullToZero(item.priceStandard()),
				item.cover(),
				item.link(),
				item.usedType(),
				item.categoryName(),
				item.publisher());
	}

	private static MarketAlbumDetailResponse toMarketAlbumDetail(AladinUsedMusicItem item) {
		return new MarketAlbumDetailResponse(
				item.itemId(),
				normalizeTitle(item.title()),
				nullToEmpty(item.author()),
				mediaType(item),
				nullToZero(item.priceSales()),
				nullToZero(item.priceStandard()),
				item.cover(),
				item.link(),
				item.usedType(),
				item.categoryName(),
				item.publisher(),
				item.description(),
				item.pubDate(),
				item.isbn(),
				item.isbn13(),
				item.mallType(),
				item.stockStatus(),
				nullToZero(item.mileage()),
				nullToZero(item.salesPoint()),
				item.adult(),
				nullToZero(item.customerReviewRank()),
				item.subInfo());
	}

	private static String normalizeTitle(String title) {
		if (title == null) {
			return null;
		}
		return title.startsWith("[중고] ") ? title.substring("[중고] ".length()) : title;
	}

	private static MediaType mediaType(AladinUsedMusicItem item) {
		String value = (nullToEmpty(item.categoryName()) + " " + nullToEmpty(item.title())).toUpperCase(Locale.ROOT);
		if (value.contains("LP")) {
			return MediaType.LP;
		}
		if (value.contains("음반")) {
			return MediaType.CD;
		}
		return MediaType.ETC;
	}

	private static int nullToZero(Integer value) {
		return value == null ? 0 : value;
	}

	private static String nullToEmpty(String value) {
		return value == null ? "" : value;
	}
}
