package com.discpedia.service.catalog;

import java.util.List;
import java.util.Optional;

public interface CatalogClient {

	AlbumPage search(String query, int limit, int offset);

	Optional<CatalogAlbum> findAlbum(long albumId);

	default Optional<CatalogAlbum> findCollectionAlbum(long albumId) {
		return findAlbum(albumId);
	}

	record AlbumPage(List<CatalogAlbum> items, int total) {

		public static AlbumPage empty() {
			return new AlbumPage(List.of(), 0);
		}
	}
}
