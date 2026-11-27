package com.discpedia.service.ai;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.V1AiDtos.AnalysisCounts;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserFavoriteArtistRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class AiUserSignals {

	private static final int INPUT_LIMIT = 8;
	private static final PageRequest RECENT = PageRequest.of(0, INPUT_LIMIT, Sort.by(
			Sort.Order.desc("updatedAt"), Sort.Order.desc("id")));

	private final CollectionItemRepository collections;
	private final ReviewRepository reviews;
	private final UserFavoriteArtistRepository artists;

	@Transactional(readOnly = true)
	public Signals forUser(long userId) {
		var recentCollections = albums(userId, CollectionStatus.OWNED);
		var wishlist = albums(userId, CollectionStatus.WISHLIST);
		var favoriteReviews = reviews.findByUserIdAndRatingGreaterThanEqual(userId, 4, RECENT).stream()
				.map(review -> new RatedAlbum(review.getAlbumTitle(), review.getAlbumArtistName(), review.getRating()))
				.toList();
		var favoriteArtists = artists.findByUserIdWithArtist(userId).stream().limit(INPUT_LIMIT)
				.map(favorite -> favorite.getArtist().getName())
				.toList();
		return new Signals(recentCollections, favoriteReviews, wishlist, favoriteArtists);
	}

	private List<Album> albums(long userId, CollectionStatus status) {
		return collections.searchByUser(userId, null, status, null, RECENT).stream()
				.map(album -> new Album(album.getAlbumTitle(), album.getAlbumArtistName(), album.getAlbumMediaType()))
				.toList();
	}

	record Signals(List<Album> owned, List<RatedAlbum> reviews, List<Album> wishlist, List<String> favoriteArtists) {

		AnalysisCounts counts() {
			return new AnalysisCounts(owned.size(), reviews.size(), wishlist.size());
		}

		boolean hasPreferences() {
			return !(owned.isEmpty() && reviews.isEmpty() && wishlist.isEmpty() && favoriteArtists.isEmpty());
		}
	}

	record Album(String title, String artist, MediaType mediaType) {
	}

	record RatedAlbum(String title, String artist, double rating) {
	}
}
