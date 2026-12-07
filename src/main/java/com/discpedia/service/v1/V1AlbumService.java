package com.discpedia.service.v1;

import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumDetailResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumSearchResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumUsedInfoResponse;
import com.discpedia.entity.ReviewReportEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.service.portfolio.CollectionValuationService;
import java.time.Clock;
import java.time.LocalDate;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import com.discpedia.service.catalog.CatalogAlbum;
import com.discpedia.service.catalog.CatalogClient;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1AlbumService {

	private final CatalogClient catalog;
	private final AladinUsedMusicClient usedMusic;
	private final ReviewRepository reviewRepository;
	private final MarketPriceSnapshotRepository prices;
	private final Clock clock;

	public AlbumSearchResponse searchAlbums(String query, String artist, int limit, int offset) {
		validateSearchParameters(limit, offset);
		var response = catalog.search(searchQuery(query, artist), limit, offset);
		return new AlbumSearchResponse(limit, offset, response.total(),
				response.items().stream().map(V1AlbumService::toAlbumResponse).toList());
	}

	@Transactional(readOnly = true)
	public AlbumDetailResponse album(Long userId, Long albumId) {
		CatalogAlbum album = requireAlbum(albumId);
		var reviews = reviewRepository.findVisibleByAladinItemId(albumId, userId, ReviewReportEntity.HIDE_THRESHOLD);
		return new AlbumDetailResponse(
				album.id(), album.title(), album.artist(), album.mediaType(), album.releaseDate(),
				album.coverUrl(), album.productUrl(), album.publisher(), album.categoryName(),
				album.salePrice(), album.listPrice(), album.description(), album.isbn(), album.isbn13(),
				album.mallType(), album.stockStatus(), album.mileage(), album.salesPoint(), album.adult(),
				album.fixedPrice(), album.customerReviewRank(), album.extraInfo(),
				usedInfo(album), V1AlbumMapper.reviewSummary(reviews));
	}

	CatalogAlbum requireAlbum(long albumId) {
		return catalog.findAlbum(albumId)
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ALBUM_NOT_FOUND", "Album not found"));
	}

	private AlbumUsedInfoResponse usedInfo(CatalogAlbum album) {
		long albumId = album.id();
		if (usedMusic.isUnavailable()) {
			var today = LocalDate.ofInstant(clock.instant(), CollectionValuationService.ZONE);
			return prices.findFirstByAladinItemIdAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(albumId, today)
					.map(snapshot -> new AlbumUsedInfoResponse(nullToZero(snapshot.getRepresentativePrice()),
							album.listPrice(), null, null, snapshot.getListingCount(), snapshot.getSnapshotDate()))
					.orElseGet(() -> new AlbumUsedInfoResponse(0, 0, null, null, null, null));
		}
		AladinUsedMusicResponse response = usedMusic.fetchUsedMusicDetail(albumId);
		var item = response == null || response.items().isEmpty() ? null : response.items().get(0);
		if (item == null || !Long.valueOf(albumId).equals(item.itemId())) {
			return new AlbumUsedInfoResponse(0, 0, null, null, null, null);
		}
		return new AlbumUsedInfoResponse(
				nullToZero(item.priceSales()), nullToZero(item.priceStandard()), item.usedType(), item.subInfo(), null, null);
	}

	private static AlbumResponse toAlbumResponse(CatalogAlbum item) {
		return new AlbumResponse(item.id(), item.title(), item.artist(), item.mediaType(),
				item.releaseDate(), item.coverUrl(), item.productUrl(), item.publisher(), item.categoryName(),
				item.salePrice(), item.listPrice());
	}

	private static String searchQuery(String query, String artist) {
		return artist == null || artist.isBlank() ? query : query + " " + artist;
	}

	private static void validateSearchParameters(int limit, int offset) {
		if (limit < 1 || limit > 50) {
			throw new IllegalArgumentException("limit must be between 1 and 50");
		}
		if (offset < 0 || offset > 199) {
			throw new IllegalArgumentException("offset must be between 0 and 199");
		}
	}

	private static int nullToZero(Integer value) {
		return value == null ? 0 : value;
	}
}
