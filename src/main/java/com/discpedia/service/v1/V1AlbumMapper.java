package com.discpedia.service.v1;

import com.discpedia.dto.v1.V1AlbumDtos.AlbumArtistResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumBriefResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumSummaryResponse;
import com.discpedia.dto.v1.V1AlbumDtos.CollectionStateResponse;
import com.discpedia.dto.v1.V1AlbumDtos.MarketSummaryResponse;
import com.discpedia.dto.v1.V1AlbumDtos.ReviewSummaryResponse;
import com.discpedia.entity.AlbumEntity;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.ReviewEntity;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class V1AlbumMapper {

	private V1AlbumMapper() {
	}

	static AlbumSummaryResponse toSummary(AlbumEntity album, double averageRating, int reviewCount) {
		return new AlbumSummaryResponse(
				album.getId(),
				album.getTitle(),
				album.getArtist().getName(),
				album.getReleaseDate(),
				album.getMediaType(),
				album.getGenre(),
				album.getStatus(),
				album.getCoverImageUrl(),
				album.getListPrice(),
				album.getSalePrice(),
				round1(averageRating),
				reviewCount);
	}

	static AlbumBriefResponse toBrief(AlbumEntity album) {
		return new AlbumBriefResponse(
				album.getId(),
				album.getTitle(),
				album.getArtist().getName(),
				album.getCoverImageUrl());
	}

	static AlbumArtistResponse toArtist(AlbumEntity album) {
		return new AlbumArtistResponse(album.getArtist().getId(), album.getArtist().getName());
	}

	static ReviewSummaryResponse reviewSummary(List<ReviewEntity> reviews) {
		Map<String, Integer> distribution = new LinkedHashMap<>();
		for (int score = 5; score >= 1; score--) {
			distribution.put(String.valueOf(score), 0);
		}
		double total = 0.0;
		for (ReviewEntity review : reviews) {
			total += review.getRating();
			int bucket = Math.max(1, Math.min(5, (int) Math.round(review.getRating())));
			distribution.put(String.valueOf(bucket), distribution.get(String.valueOf(bucket)) + 1);
		}
		double average = reviews.isEmpty() ? 0.0 : total / reviews.size();
		return new ReviewSummaryResponse(round1(average), reviews.size(), distribution);
	}

	static MarketSummaryResponse marketSummary(List<CollectionItemEntity> items, AlbumEntity album) {
		int lowest = items.stream()
				.mapToInt(CollectionItemEntity::getCurrentEstimatedPrice)
				.min()
				.orElse(album.getSalePrice());
		return new MarketSummaryResponse(lowest, items.size());
	}

	static CollectionStateResponse collectionState(CollectionItemEntity item) {
		if (item == null) {
			return new CollectionStateResponse(false, null, false);
		}
		return switch (item.getStatus()) {
			case OWNED -> new CollectionStateResponse(true, item.getId(), false);
			case WISHLIST -> new CollectionStateResponse(false, item.getId(), true);
		};
	}

	static double round1(double value) {
		return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
	}
}
