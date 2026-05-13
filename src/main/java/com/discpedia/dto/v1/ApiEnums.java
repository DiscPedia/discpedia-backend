package com.discpedia.dto.v1;

public final class ApiEnums {

	private ApiEnums() {
	}

	public enum MediaType {
		LP,
		CD,
		ETC
	}

	public enum CollectionStatus {
		OWNED,
		WISHLIST
	}

	public enum AlbumCondition {
		NEW,
		SEALED,
		USED
	}

	public enum ReviewSort {
		LATEST,
		RATING_DESC,
		RATING_ASC
	}
}
