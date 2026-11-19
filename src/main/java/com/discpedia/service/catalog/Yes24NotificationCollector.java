package com.discpedia.service.catalog;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.service.catalog.CatalogClient.AlbumPage;
import com.discpedia.service.notification.NotificationQueue;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "yes24", matchIfMissing = true)
public class Yes24NotificationCollector {

	private static final int PAGE_SIZE = 100;
	private static final int NEW_RELEASE_PAGES = 10;
	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	private final Yes24CatalogClient catalog;
	private final CollectionItemRepository collections;
	private final NotificationQueue queue;
	private final Clock clock;

	public void collect() {
		Instant scheduledAt = LocalDate.ofInstant(clock.instant(), SEOUL).atTime(9, 0).atZone(SEOUL).toInstant();
		var releases = readFeed("new_release", page -> catalog.newProducts(page, PAGE_SIZE), NEW_RELEASE_PAGES);
		int newReleases = queue.captureNewReleases(releases, scheduledAt);

		Map<Long, CatalogAlbum> preorders = new LinkedHashMap<>();
		var reservations = readFeed("reservation", page -> catalog.reservationProducts(page, PAGE_SIZE), Integer.MAX_VALUE);
		reservations.forEach(album -> addPreorder(preorders, album));
		releases.forEach(album -> addPreorder(preorders, album));
		addWishlistPreorders(preorders);
		int preorderCount = queue.capturePreorders(preorders.values(), scheduledAt);
		log.info("notifications_collected newReleases={} preorders={} scheduledAt={}", newReleases, preorderCount, scheduledAt);
	}

	private void addWishlistPreorders(Map<Long, CatalogAlbum> preorders) {
		for (long albumId : collections.findAlbumIdsByStatus(CollectionStatus.WISHLIST)) {
			if (preorders.containsKey(albumId) || !CatalogAlbumId.isYes24(albumId)) {
				continue;
			}
			try {
				catalog.findAlbum(albumId).ifPresent(album -> addPreorder(preorders, album));
			}
			catch (V1ApiException ex) {
				log.warn("notification_wishlist_lookup_failed albumId={} errorCode={}", albumId, ex.getErrorCode());
			}
		}
	}

	private static List<CatalogAlbum> readFeed(String feed, IntFunction<AlbumPage> fetchPage, int maxPages) {
		Map<Long, CatalogAlbum> albums = new LinkedHashMap<>();
		try {
			for (int page = 1; page <= maxPages; page++) {
				var result = fetchPage.apply(page);
				result.items().stream().filter(Yes24NotificationCollector::isAlbum)
						.forEach(album -> albums.putIfAbsent(album.id(), album));
				if ((long) page * PAGE_SIZE >= result.total()) {
					break;
				}
			}
			return List.copyOf(albums.values());
		}
		catch (V1ApiException ex) {
			log.warn("notification_feed_lookup_failed feed={} errorCode={}", feed, ex.getErrorCode());
			return List.of();
		}
	}

	private static void addPreorder(Map<Long, CatalogAlbum> preorders, CatalogAlbum album) {
		if (isAlbum(album) && album.stockStatus() != null && "예약판매".equals(album.stockStatus().strip())) {
			preorders.putIfAbsent(album.id(), album);
		}
	}

	private static boolean isAlbum(CatalogAlbum album) {
		return album.mediaType() == MediaType.LP || album.mediaType() == MediaType.CD;
	}
}
