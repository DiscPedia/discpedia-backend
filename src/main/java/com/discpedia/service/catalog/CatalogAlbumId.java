package com.discpedia.service.catalog;

final class CatalogAlbumId {

	// Preserve previously issued Aladin IDs and provide a disjoint JSON-safe range for YES24.
	private static final long YES24_OFFSET = 1_000_000_000_000L;

	private CatalogAlbumId() {
	}

	static boolean isValidYes24ProductId(Long productId) {
		return productId != null && productId > 0 && productId < YES24_OFFSET;
	}

	static long fromYes24(long productId) {
		if (!isValidYes24ProductId(productId)) {
			throw new IllegalArgumentException("Invalid YES24 product ID");
		}
		return YES24_OFFSET + productId;
	}

	static boolean isYes24(long albumId) {
		return albumId > YES24_OFFSET && albumId < 2 * YES24_OFFSET;
	}

	static long toYes24(long albumId) {
		return albumId - YES24_OFFSET;
	}

	static boolean isLegacy(long albumId) {
		return albumId > 0 && albumId < YES24_OFFSET;
	}
}
