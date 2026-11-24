package com.discpedia.service.catalog;

import com.discpedia.exception.V1ApiException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriBuilder;

@Component
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "yes24", matchIfMissing = true)
class Yes24CatalogClient implements CatalogClient {

	private static final String MUSIC_CATEGORY_ID = "003";
	private static final String RESERVATION_CATEGORY_ID = "003001018";
	private static final String USED_MUSIC_CATEGORY_ID = "018001003";

	private final RestClient client;
	private final String apiKey;
	private final LegacyAlbumSnapshots legacy;

	Yes24CatalogClient(
			@Qualifier("yes24RestClient") RestClient client,
			@Value("${yes24.api-key:}") String apiKey,
			LegacyAlbumSnapshots legacy) {
		this.client = client;
		this.apiKey = apiKey.strip();
		this.legacy = legacy;
	}

	@Override
	public AlbumPage search(String query, int limit, int offset) {
		int page = offset / limit + 1;
		int skip = offset % limit;
		AlbumPage first = searchPage(query, page, limit);
		if (skip == 0 || offset >= first.total()) {
			return skip == 0 ? first : new AlbumPage(List.of(), first.total());
		}
		var items = new ArrayList<>(first.items().stream().skip(skip).toList());
		if (items.size() < limit && (long) page * limit < first.total()) {
			items.addAll(searchPage(query, page + 1, limit).items());
		}
		return new AlbumPage(items.stream().limit(limit).toList(), first.total());
	}

	@Override
	public Optional<CatalogAlbum> findAlbum(long albumId) {
		if (CatalogAlbumId.isLegacy(albumId)) {
			return legacy.findAlbum(albumId);
		}
		if (!CatalogAlbumId.isYes24(albumId)) {
			return Optional.empty();
		}
		long productId = CatalogAlbumId.toYes24(albumId);
		return fetch(builder -> builder.path("/goods/itemDetail")
				.queryParam("searchType", "ItemId")
				.queryParam("query", productId)
				.queryParam("detail", "Y")
				.build(), Set.of("GOODS_001", "GOODS_002"))
				.items().stream()
				.filter(item -> item.id() == albumId)
				.findFirst();
	}

	AlbumPage newProducts(int page, int size) {
		return newProducts(MUSIC_CATEGORY_ID, page, size);
	}

	AlbumPage reservationProducts(int page, int size) {
		return newProducts(RESERVATION_CATEGORY_ID, page, size);
	}

	AlbumPage usedBestsellers(int page, int size) {
		try {
			return fetch(builder -> builder.path("/category/bestseller")
					.queryParam("categoryId", USED_MUSIC_CATEGORY_ID)
					.queryParam("page", page)
					.queryParam("pageSize", size)
					.build(), Set.of());
		}
		catch (V1ApiException ex) {
			throw new V1ApiException(ex.getStatus(), "USED_MARKET_UNAVAILABLE", "YES24 used listings are unavailable");
		}
	}

	private AlbumPage newProducts(String categoryId, int page, int size) {
		return fetch(builder -> builder.path("/category/newproduct")
				.queryParam("categoryId", categoryId)
				.queryParam("sort", "RegDate")
				.queryParam("page", page)
				.queryParam("pageSize", size)
				.build(), Set.of("NEW_001"));
	}

	private AlbumPage searchPage(String query, int page, int limit) {
		return fetch(builder -> builder.path("/goods/itemList")
				.queryParam("category", "MUSIC")
				.queryParam("query", "{query}")
				.queryParam("page", page)
				.queryParam("pageSize", limit)
				.build(query), Set.of("SEARCH_001"));
	}

	private AlbumPage fetch(Function<UriBuilder, URI> uri, Set<String> emptyCodes) {
		if (apiKey.isEmpty()) {
			throw new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "CATALOG_UNAVAILABLE",
					"YES24 catalog is not configured");
		}
		try {
			return client.get().uri(uri)
					.header("X-Api-Key", apiKey)
					.accept(MediaType.APPLICATION_JSON)
					.exchange((request, response) -> {
						var status = response.getStatusCode();
						if (!status.is2xxSuccessful() && status.value() != 404) {
							throw providerError(status.value());
						}
						return parsePage(response.bodyTo(Yes24Response.class), emptyCodes);
					});
		}
		catch (RestClientException ex) {
			// Provider errors can include request headers or response data. Keep them out of API errors and logs.
			throw providerError(0);
		}
	}

	private static AlbumPage parsePage(Yes24Response response, Set<String> emptyCodes) {
		if (response != null && response.success() && response.data() != null && response.data().items() != null) {
			var data = response.data();
			var items = data.items().stream().filter(Objects::nonNull)
					.filter(Yes24Response.Item::isMusic)
					.filter(item -> CatalogAlbumId.isValidYes24ProductId(item.itemId()))
					.map(Yes24Response.Item::toAlbum)
					.toList();
			return new AlbumPage(items, data.totalCount() == null ? items.size() : data.totalCount());
		}
		if (response != null && response.errorCode() != null && emptyCodes.contains(response.errorCode())) {
			return AlbumPage.empty();
		}
		throw providerError(0);
	}

	private static V1ApiException providerError(int status) {
		if (status == 401 || status == 403 || status == 429 || status == 503) {
			return new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "CATALOG_UNAVAILABLE",
					"YES24 catalog is unavailable");
		}
		return new V1ApiException(HttpStatus.BAD_GATEWAY, "CATALOG_UPSTREAM_ERROR",
				"Could not read the YES24 catalog");
	}
}
