package com.discpedia.service.v1;

import com.discpedia.dto.v1.V1HomeDtos.HomeAlbumResponse;
import com.discpedia.dto.v1.V1HomeDtos.HomeFavoriteArtistNewsResponse;
import com.discpedia.dto.v1.V1HomeDtos.HomeFeedResponse;
import com.discpedia.dto.v1.V1HomeDtos.HomeHeadlineResponse;
import com.discpedia.dto.v1.V1HomeDtos.HomeMarketAlbumResponse;
import com.discpedia.dto.v1.V1HomeDtos.HomeTrendingCommentResponse;
import com.discpedia.entity.AlbumEntity;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.repository.AlbumRepository;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserFavoriteArtistRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1HomeService {

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	private final AlbumRepository albumRepository;
	private final CollectionItemRepository collectionItemRepository;
	private final ReviewRepository reviewRepository;
	private final UserFavoriteArtistRepository favoriteArtistRepository;

	@Transactional(readOnly = true)
	public HomeFeedResponse home(Long userId, int newReleaseLimit, int marketLimit, int commentLimit, int artistNewsLimit) {
		List<AlbumEntity> releases = albumRepository.findRecent(PageRequest.of(0, safeLimit(newReleaseLimit)));
		List<CollectionItemEntity> marketItems = collectionItemRepository.findRecentWithAlbum(
				PageRequest.of(0, safeLimit(marketLimit)));
		List<ReviewEntity> reviews = reviewRepository.findTrending(PageRequest.of(0, safeLimit(commentLimit)));
		List<Long> favoriteArtistIds = favoriteArtistRepository.findByUserIdWithArtist(userId).stream()
				.map(favorite -> favorite.getArtist().getId())
				.toList();
		List<HomeFavoriteArtistNewsResponse> news = releases.stream()
				.filter(album -> favoriteArtistIds.contains(album.getArtist().getId()))
				.limit(safeLimit(artistNewsLimit))
				.map(album -> new HomeFavoriteArtistNewsResponse(
						album.getId(),
						album.getArtist().getId(),
						album.getArtist().getName(),
						album.getTitle(),
						"관심 아티스트 신보",
						album.getMediaType(),
						"관심 아티스트",
						album.getId()))
				.toList();
		return new HomeFeedResponse(
				headline(releases),
				releases.stream().map(V1HomeService::toHomeAlbum).toList(),
				marketItems.stream().map(this::toMarketAlbum).toList(),
				reviews.stream().map(V1HomeService::toTrendingComment).toList(),
				news);
	}

	private static HomeHeadlineResponse headline(List<AlbumEntity> releases) {
		if (releases.isEmpty()) {
			return null;
		}
		AlbumEntity album = releases.get(0);
		return new HomeHeadlineResponse(
				album.getStatus(),
				album.getArtist().getName() + " - " + album.getTitle(),
				album.getStatus().name(),
				album.getId());
	}

	private static HomeAlbumResponse toHomeAlbum(AlbumEntity album) {
		return new HomeAlbumResponse(
				album.getId(),
				album.getTitle(),
				album.getArtist().getName(),
				album.getReleaseDate(),
				album.getMediaType(),
				album.getStatus(),
				album.getCoverImageUrl());
	}

	private HomeMarketAlbumResponse toMarketAlbum(CollectionItemEntity item) {
		AlbumEntity album = item.getAlbum();
		long listingCount = collectionItemRepository.findByAlbumIdWithAlbum(album.getId()).size();
		return new HomeMarketAlbumResponse(
				album.getId(),
				album.getTitle(),
				album.getArtist().getName(),
				album.getMediaType(),
				album.getCoverImageUrl(),
				item.getCurrentEstimatedPrice(),
				(int) listingCount);
	}

	private static HomeTrendingCommentResponse toTrendingComment(ReviewEntity review) {
		AlbumEntity album = review.getAlbum();
		return new HomeTrendingCommentResponse(
				review.getId(),
				album.getId(),
				album.getTitle(),
				album.getArtist().getName(),
				review.getUser().getNickname(),
				(int) Math.round(review.getRating()),
				review.getContent(),
				review.getLikeCount(),
				review.getCommentCount(),
				LocalDateTime.ofInstant(review.getCreatedAt(), SEOUL));
	}

	private static int safeLimit(int value) {
		return Math.min(Math.max(value, 1), 50);
	}
}
