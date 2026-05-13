package com.discpedia.service.v1;

import com.discpedia.dto.v1.V1AlbumDtos.AlbumBriefResponse;
import com.discpedia.dto.v1.V1AlbumDtos.ReviewSummaryResponse;
import com.discpedia.entity.ReviewEntity;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class V1AlbumMapper {

	private V1AlbumMapper() {
	}

	static AlbumBriefResponse toBrief(ReviewEntity review) {
		return new AlbumBriefResponse(
				review.getSpotifyAlbumId(),
				review.getAlbumTitle(),
				review.getAlbumArtistName(),
				review.getAlbumCoverImageUrl());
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

	private static double round1(double value) {
		return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
	}
}
