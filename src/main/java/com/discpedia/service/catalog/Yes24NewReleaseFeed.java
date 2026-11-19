package com.discpedia.service.catalog;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1NewReleaseDtos.NewReleaseResponse;
import com.discpedia.service.v1.NewReleaseFeed;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "yes24", matchIfMissing = true)
class Yes24NewReleaseFeed implements NewReleaseFeed {

	private static final int FETCH_SIZE = 100;
	private static final int FILTER_SCAN_PAGES = 2;
	private static final Duration FILTER_CACHE_TTL = Duration.ofMinutes(5);

	private final Yes24CatalogClient catalog;
	private final Clock clock;

	private CachedReleases cache;

	@Override
	public PageResponse<NewReleaseResponse> newReleases(MediaType mediaType, MusicGenre genre, int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 50);
		if (safePage == Integer.MAX_VALUE) {
			return response(List.of(), safePage, safeSize, 0);
		}
		if (mediaType == null && genre == null) {
			var upstream = catalog.newProducts(safePage + 1, safeSize);
			return response(upstream.items(), safePage, safeSize, upstream.total());
		}

		var filtered = recentReleases().stream()
				.filter(album -> mediaType == null || album.mediaType() == mediaType)
				.filter(album -> genre == null || MusicGenre.fromCategory(album.categoryId(), album.categoryName()) == genre)
				.toList();
		var items = filtered.stream().skip((long) safePage * safeSize).limit(safeSize).toList();
		return response(items, safePage, safeSize, filtered.size());
	}

	private synchronized List<CatalogAlbum> recentReleases() {
		if (cache != null && clock.instant().isBefore(cache.expiresAt())) {
			return cache.items();
		}
		var items = new LinkedHashMap<Long, CatalogAlbum>();
		for (int page = 1; page <= FILTER_SCAN_PAGES; page++) {
			var upstream = catalog.newProducts(page, FETCH_SIZE);
			upstream.items().forEach(album -> items.putIfAbsent(album.id(), album));
			if (page * FETCH_SIZE >= upstream.total()) {
				break;
			}
		}
		cache = new CachedReleases(List.copyOf(items.values()), clock.instant().plus(FILTER_CACHE_TTL));
		return cache.items();
	}

	private static PageResponse<NewReleaseResponse> response(List<CatalogAlbum> items, int page, int size, int total) {
		int totalPages = (int) ((total + (long) size - 1) / size);
		var releases = items.stream().map(Yes24NewReleaseFeed::toResponse).toList();
		return new PageResponse<>(releases, page, size, total, totalPages, (long) page + 1 < totalPages);
	}

	private static NewReleaseResponse toResponse(CatalogAlbum album) {
		return new NewReleaseResponse(album.id(), album.id(), album.title(), album.artist(), album.mediaType(),
				album.releaseDate(), album.salePrice(), album.listPrice(), album.coverUrl(), album.productUrl(),
				album.categoryName(), album.publisher());
	}

	private record CachedReleases(List<CatalogAlbum> items, Instant expiresAt) {
	}
}
