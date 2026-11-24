package com.discpedia.service.catalog;

import com.discpedia.dto.aladin.AladinMusicReleaseItem;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.AladinMusicReleaseType;
import com.discpedia.service.aladin.AladinAlbumClient;
import com.discpedia.service.aladin.AladinMusicReleaseClient;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "aladin")
public class LegacyAladinCatalogClient implements CatalogClient {

	private final AladinAlbumClient albums;
	private final AladinMusicReleaseClient releases;

	@Override
	public AlbumPage search(String query, int limit, int offset) {
		var response = albums.searchAlbums(query, offset / limit + 1, limit, "Accuracy");
		if (response == null) {
			return AlbumPage.empty();
		}
		var items = response.items().stream()
				.filter(item -> item.itemId() != null)
				.map(LegacyAladinCatalogClient::toAlbum)
				.toList();
		return new AlbumPage(items, response.totalResults() == null ? items.size() : response.totalResults());
	}

	@Override
	public Optional<CatalogAlbum> findAlbum(long albumId) {
		return matchingAlbum(albumId, albums.fetchAlbumDetail(albumId));
	}

	@Override
	public Optional<CatalogAlbum> findCollectionAlbum(long albumId) {
		return matchingAlbum(albumId, releases.fetchMusicReleaseDetail(albumId));
	}

	private static Optional<CatalogAlbum> matchingAlbum(long albumId, AladinMusicReleaseResponse response) {
		if (response == null || response.items().isEmpty()) {
			return Optional.empty();
		}
		return Optional.of(response.items().get(0))
				.filter(item -> Long.valueOf(albumId).equals(item.itemId()))
				.map(LegacyAladinCatalogClient::toAlbum);
	}

	private static CatalogAlbum toAlbum(AladinMusicReleaseItem item) {
		return new CatalogAlbum(item.itemId(), item.title(), item.author(), mediaType(item.title()), item.pubDate(),
				item.cover(), item.link(), item.publisher(), item.categoryId(), item.categoryName(),
				price(item.priceSales()), price(item.priceStandard()), item.description(), item.isbn(), item.isbn13(),
				item.mallType(), item.stockStatus(), price(item.mileage()), price(item.salesPoint()),
				item.adult(), item.fixedPrice(), price(item.customerReviewRank()), item.subInfo());
	}

	static MediaType mediaType(String title) {
		return AladinMusicReleaseType.fromTitle(title) == AladinMusicReleaseType.LP ? MediaType.LP : MediaType.CD;
	}

	static int price(Integer value) {
		return value == null ? 0 : value;
	}
}
