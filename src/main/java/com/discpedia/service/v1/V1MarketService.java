package com.discpedia.service.v1;

import com.discpedia.dto.aladin.AladinUsedMusicItem;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumResponse;
import com.discpedia.service.catalog.Yes24UsedMarketFeed;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class V1MarketService {

	private static final int MAX_MEDIA_FILTER_SCAN_PAGES = 5;

	private final AladinUsedMusicClient aladinUsedMusicClient;
	private final Optional<Yes24UsedMarketFeed> yes24UsedMarket;

	public PageResponse<MarketAlbumResponse> marketAlbums(int page, int size) {
		return marketAlbums(null, null, page, size);
	}

	public PageResponse<MarketAlbumResponse> marketAlbums(MediaType mediaType, MusicGenre genre, int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 50);
		if (yes24UsedMarket.isPresent()) {
			return yes24UsedMarket.orElseThrow().browse(mediaType, genre, safePage, safeSize);
		}
		if (genre != null) {
			return filteredMarketAlbums(mediaType, genre, safePage, safeSize);
		}
		if (mediaType != null) {
			return mediaFilteredMarketAlbums(mediaType, safePage, safeSize);
		}
		AladinUsedMusicResponse response = aladinUsedMusicClient.fetchLatestUsedMusic(safePage + 1, safeSize);
		List<MarketAlbumResponse> items = latestUsedMarketAlbums(response, mediaType, null);
		long totalItems = totalItems(response, mediaType, items);
		int totalPages = totalItems == 0 ? 0 : (int) Math.ceil((double) totalItems / safeSize);
		return new PageResponse<>(
				items,
				safePage,
				safeSize,
				totalItems,
				totalPages,
				safePage + 1 < totalPages);
	}

	private PageResponse<MarketAlbumResponse> mediaFilteredMarketAlbums(MediaType mediaType, int safePage, int safeSize) {
		int requiredItems = ((safePage + 1) * safeSize) + 1;
		Map<String, MarketAlbumResponse> albums = new LinkedHashMap<>();
		for (int start = 1; start <= MAX_MEDIA_FILTER_SCAN_PAGES && albums.size() < requiredItems; start++) {
			AladinUsedMusicResponse response = aladinUsedMusicClient.fetchLatestUsedMusic(start, safeSize);
			for (MarketAlbumResponse album : latestUsedMarketAlbums(response, mediaType, null)) {
				albums.putIfAbsent(dedupKey(album, albums.size()), album);
			}
			if (!hasMoreSourcePages(response, start, safeSize)) {
				break;
			}
		}
		List<MarketAlbumResponse> filteredItems = albums.values().stream().toList();
		List<MarketAlbumResponse> pageItems = filteredItems.stream()
				.skip((long) safePage * safeSize)
				.limit(safeSize)
				.toList();
		long totalItems = filteredItems.size();
		int totalPages = totalItems == 0 ? 0 : (int) Math.ceil((double) totalItems / safeSize);
		return new PageResponse<>(
				pageItems,
				safePage,
				safeSize,
				totalItems,
				totalPages,
				filteredItems.size() > (long) (safePage + 1) * safeSize);
	}

	public List<MarketAlbumResponse> latestUsedMarketAlbums(int limit) {
		int safeLimit = Math.min(Math.max(limit, 1), 50);
		if (yes24UsedMarket.isPresent()) {
			return marketAlbums(0, safeLimit).items();
		}
		return latestUsedMarketAlbums(aladinUsedMusicClient.fetchLatestUsedMusic(1, safeLimit));
	}

	private static List<MarketAlbumResponse> latestUsedMarketAlbums(AladinUsedMusicResponse response) {
		return latestUsedMarketAlbums(response, null, null);
	}

	private PageResponse<MarketAlbumResponse> filteredMarketAlbums(
			MediaType mediaType,
			MusicGenre genre,
			int safePage,
			int safeSize) {
		Map<String, MarketAlbumResponse> albums = new LinkedHashMap<>();
		boolean sourceHasNext = false;
		for (Integer categoryId : genre.categoryIds()) {
			AladinUsedMusicResponse response = aladinUsedMusicClient.fetchLatestUsedMusic(safePage + 1, safeSize, categoryId);
			sourceHasNext = sourceHasNext || hasMoreSourcePages(response, safePage + 1, safeSize);
			for (MarketAlbumResponse album : latestUsedMarketAlbums(response, mediaType, genre)) {
				albums.putIfAbsent(dedupKey(album, albums.size()), album);
			}
		}
		List<MarketAlbumResponse> filteredItems = albums.values().stream().toList();
		List<MarketAlbumResponse> pageItems = filteredItems.stream().limit(safeSize).toList();
		boolean hasNext = filteredItems.size() > safeSize || sourceHasNext;
		long totalItems = hasNext
				? Math.max(filteredItems.size(), ((long) safePage + 1) * safeSize + 1)
				: filteredItems.size();
		int totalPages = totalItems == 0 ? 0 : (int) Math.ceil((double) totalItems / safeSize);
		return new PageResponse<>(
				pageItems,
				safePage,
				safeSize,
				totalItems,
				totalPages,
				hasNext);
	}

	private static List<MarketAlbumResponse> latestUsedMarketAlbums(
			AladinUsedMusicResponse response,
			MediaType mediaType,
			MusicGenre genre) {
		return response == null
				? List.of()
				: response.items().stream()
						.filter(item -> matchesMediaType(item, mediaType))
						.filter(item -> matchesGenre(item, genre))
						.map(V1MarketService::toMarketAlbum)
						.toList();
	}

	private static long totalItems(
			AladinUsedMusicResponse response,
			MediaType mediaType,
			List<MarketAlbumResponse> filteredItems) {
		if (mediaType != null) {
			return filteredItems.size();
		}
		return response == null || response.totalResults() == null ? 0 : response.totalResults();
	}

	private static boolean matchesMediaType(AladinUsedMusicItem item, MediaType mediaType) {
		return mediaType == null || mediaType(item) == mediaType;
	}

	private static boolean matchesGenre(AladinUsedMusicItem item, MusicGenre genre) {
		return genre == null || genre.matches(item.categoryId(), item.categoryName());
	}

	private static String dedupKey(MarketAlbumResponse album, int fallbackIndex) {
		if (album.aladinItemId() == null) {
			return "missing:" + fallbackIndex;
		}
		return album.aladinItemId().toString();
	}

	private static boolean hasMoreSourcePages(AladinUsedMusicResponse response, int start, int safeSize) {
		if (response == null || response.items().isEmpty()) {
			return false;
		}
		if (response.totalResults() == null) {
			return response.items().size() >= safeSize;
		}
		int totalPages = response.totalResults() == 0
				? 0
				: (int) Math.ceil((double) response.totalResults() / safeSize);
		return start < totalPages;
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
