package com.discpedia.service.catalog;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "yes24", matchIfMissing = true)
public class Yes24UsedMarketFeed {

	private static final int SOURCE_PAGE_SIZE = 100;
	private static final int MAX_SOURCE_PAGES = 2;
	private static final Duration CACHE_DURATION = Duration.ofMinutes(5);

	private final Yes24CatalogClient catalog;
	private final Clock clock;
	private List<CatalogAlbum> cached = List.of();
	private Instant expiresAt = Instant.MIN;

	public PageResponse<MarketAlbumResponse> browse(MediaType mediaType, MusicGenre genre, int page, int size) {
		var filtered = listedAlbums().stream()
				.filter(album -> mediaType == null || album.mediaType() == mediaType)
				.filter(album -> genre == null || MusicGenre.fromCategory(album.categoryId(), album.categoryName()) == genre)
				.toList();
		long offset = (long) page * size;
		var items = filtered.stream().skip(offset).limit(size).map(Yes24UsedMarketFeed::response).toList();
		return new PageResponse<>(items, page, size, filtered.size(), (filtered.size() + size - 1) / size,
				offset + size < filtered.size());
	}

	private synchronized List<CatalogAlbum> listedAlbums() {
		var now = clock.instant();
		if (now.isBefore(expiresAt)) {
			return cached;
		}
		Map<Long, CatalogAlbum> albums = new LinkedHashMap<>();
		for (int page = 1; page <= MAX_SOURCE_PAGES; page++) {
			var batch = catalog.usedBestsellers(page, SOURCE_PAGE_SIZE);
			batch.items().stream()
					.filter(album -> "판매중".equals(album.stockStatus()) && album.salePrice() > 0)
					.forEach(album -> albums.putIfAbsent(album.id(), album));
			if (page * SOURCE_PAGE_SIZE >= batch.total()) {
				break;
			}
		}
		cached = List.copyOf(albums.values());
		expiresAt = now.plus(CACHE_DURATION);
		return cached;
	}

	private static MarketAlbumResponse response(CatalogAlbum item) {
		return new MarketAlbumResponse(item.id(), item.title(), item.artist(), item.mediaType(),
				item.salePrice(), item.listPrice(), item.coverUrl(), item.productUrl(),
				"yes24Used", item.categoryName(), item.publisher());
	}
}
