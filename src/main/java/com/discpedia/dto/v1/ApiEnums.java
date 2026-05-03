package com.discpedia.dto.v1;

public final class ApiEnums {

	private ApiEnums() {
	}

	public enum MediaType {
		LP,
		CD,
		ETC
	}

	public enum AlbumStatus {
		NEW,
		PRE_ORDER,
		NORMAL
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

	public enum HomeSectionType {
		NEW_RELEASES,
		USED_MARKET,
		TRENDING_COMMENTS,
		FAVORITE_ARTIST_NEWS
	}

	public enum Genre {
		INDIE_ROCK,
		K_POP,
		JAZZ,
		CLASSIC,
		CITY_POP,
		HIPHOP,
		ROCK
	}

	public enum AlbumSection {
		NEW_RELEASES,
		POPULAR,
		RECOMMENDED
	}
}
