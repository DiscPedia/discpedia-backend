package com.discpedia.service.v1;

import com.discpedia.dto.aladin.AladinUsedMusicItem;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumSummaryResponse;
import com.discpedia.entity.AlbumEntity;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.AlbumRepository;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1MarketService {

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	private final AlbumRepository albumRepository;
	private final CollectionItemRepository collectionItemRepository;
	private final AladinUsedMusicClient aladinUsedMusicClient;

	public PageResponse<MarketAlbumResponse> marketAlbums(int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 50);
		AladinUsedMusicResponse response = aladinUsedMusicClient.fetchLatestUsedMusic(safePage + 1, safeSize);
		List<MarketAlbumResponse> items = latestUsedMarketAlbums(response);
		long totalItems = response == null ? 0 : response.totalResults();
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

	@Transactional(readOnly = true)
	public MarketAlbumSummaryResponse summary(Long albumId) {
		AlbumEntity album = albumRepository.findByIdWithArtist(albumId)
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ALBUM_NOT_FOUND", "Album not found"));
		var items = marketItems(albumId);
		int lowest = items.stream()
				.mapToInt(CollectionItemEntity::getCurrentEstimatedPrice)
				.min()
				.orElse(album.getSalePrice());
		int average = items.isEmpty()
				? album.getSalePrice()
				: (int) Math.round(items.stream().mapToInt(CollectionItemEntity::getCurrentEstimatedPrice).average().orElse(0));
		LocalDateTime updatedAt = items.stream()
				.map(CollectionItemEntity::getUpdatedAt)
				.max(Comparator.naturalOrder())
				.map(instant -> LocalDateTime.ofInstant(instant, SEOUL))
				.orElse(LocalDateTime.now(SEOUL));
		return new MarketAlbumSummaryResponse(albumId, lowest, items.size(), average, updatedAt);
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

	private java.util.List<CollectionItemEntity> marketItems(Long albumId) {
		return collectionItemRepository.findByAlbumIdWithAlbum(albumId);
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
