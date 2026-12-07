package com.discpedia.dto.v1;

import java.util.List;
import java.util.Locale;

public final class ApiEnums {

	private ApiEnums() {
	}

	public enum MediaType {
		LP,
		CD,
		ETC
	}

	public enum MusicGenre {
		INDIE_ROCK(
				List.of(6752, 5925, 5922, 9282, 6287),
				List.of("록", "모던록", "얼터너티브", "인디", "메탈", "하드코어")),
		K_POP(
				List.of(5921, 5920, 5924, 75392),
				List.of("댄스", "K-POP", "발라드", "성인가요", "트로트", "아티스트 관련상품")),
		JAZZ(
				List.of(15610, 6289),
				List.of("재즈", "JAZZ", "퓨전", "애시드")),
		CLASSIC(
				List.of(5915, 5933, 5935, 5938, 5943, 6306, 15019, 110090, 110092),
				List.of("클래식", "CLASSIC", "실내악", "피아노", "협주곡", "성악", "관현악", "교향곡", "오페라", "합창", "종교음악")),
		POP(
				List.of(5914, 9281, 5927, 15795, 9280, 67002),
				List.of("팝", "POP", "라운지", "J-POP", "프렌치")),
		HIPHOP_RNB(
				List.of(5923, 5930, 36386, 9283),
				List.of("힙합", "HIP HOP", "HIP-HOP", "R&B", "소울")),
		ELECTRONIC(
				List.of(5929, 36382),
				List.of("일렉트로닉", "하우스")),
		OST(
				List.of(5945, 5946, 5947, 211158),
				List.of("영화음악", "TV 드라마음악", "뮤지컬", "게임OST", "OST")),
		NEW_AGE(
				List.of(7738, 9284, 5942),
				List.of("뉴에이지", "연주곡", "INSTRUMENTAL")),
		WORLD(
				List.of(36385, 36383, 66981, 66983, 66984, 8187),
				List.of("포크", "컨트리", "블루스", "라틴", "보사노바", "브라질리언", "국악")),
		ETC(
				List.of(5926, 110096),
				List.of("컴필레이션", "ETC"));

		private final List<Integer> categoryIds;
		private final List<String> categoryKeywords;

		MusicGenre(List<Integer> categoryIds, List<String> categoryKeywords) {
			this.categoryIds = categoryIds;
			this.categoryKeywords = categoryKeywords;
		}

		public List<Integer> categoryIds() {
			return categoryIds;
		}

		public static MusicGenre fromCategory(Integer categoryId, String categoryName) {
			for (MusicGenre genre : values()) {
				if (categoryId != null && genre.categoryIds.contains(categoryId)) {
					return genre;
				}
			}
			for (MusicGenre genre : values()) {
				if (genre.matches(null, categoryName)) {
					return genre;
				}
			}
			return ETC;
		}

		public boolean matches(Integer categoryId, String categoryName) {
			if (categoryId != null && categoryIds.contains(categoryId)) {
				return true;
			}
			if (categoryName == null || categoryName.isBlank()) {
				return false;
			}
			String normalized = categoryName.toUpperCase(Locale.ROOT);
			return categoryKeywords.stream()
					.map(keyword -> keyword.toUpperCase(Locale.ROOT))
					.anyMatch(normalized::contains);
		}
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

	public enum ReviewReportReason {
		SPAM,
		ABUSE,
		SEXUAL,
		PERSONAL_INFO,
		OTHER
	}
}
