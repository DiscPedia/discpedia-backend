package com.discpedia.service.v1;

import com.discpedia.dto.aladin.AladinMusicReleaseItem;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import com.discpedia.dto.aladin.AladinUsedMusicItem;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumUsedInfoResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumSearchResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumDetailResponse;
import com.discpedia.entity.AladinMusicReleaseType;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.service.aladin.AladinAlbumClient;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1AlbumService {

	private static final String DEFAULT_SORT = "Accuracy";

	private final AladinAlbumClient aladinAlbumClient;
	private final AladinUsedMusicClient aladinUsedMusicClient;
	private final ReviewRepository reviewRepository;

	public AlbumSearchResponse searchAlbums(String query, String artist, int limit, int offset) {
		validateSearchParameters(limit, offset);
		String resolvedQuery = searchQuery(query, artist);
		int start = offset / limit + 1;
		AladinMusicReleaseResponse response =
				aladinAlbumClient.searchAlbums(resolvedQuery, start, limit, DEFAULT_SORT);
		List<AlbumResponse> items = response == null
				? List.of()
				: response.items().stream().map(V1AlbumService::toAlbumResponse).toList();
		return new AlbumSearchResponse(limit, offset, response == null || response.totalResults() == null
				? items.size()
				: response.totalResults(), items);
	}

	@Transactional(readOnly = true)
	public AlbumDetailResponse album(Long userId, Long aladinItemId) {
		AladinMusicReleaseItem album = aladinAlbum(aladinItemId);
		AlbumUsedInfoResponse used = usedInfo(aladinItemId);
		var reviews = reviewRepository.findByAladinItemId(aladinItemId);
		return new AlbumDetailResponse(
				album.itemId(),
				nullToEmpty(album.title()),
				nullToEmpty(album.author()),
				mediaType(album),
				album.pubDate(),
				album.cover(),
				album.link(),
				album.publisher(),
				album.categoryName(),
				nullToZero(album.priceSales()),
				nullToZero(album.priceStandard()),
				album.description(),
				album.isbn(),
				album.isbn13(),
				album.mallType(),
				album.stockStatus(),
				nullToZero(album.mileage()),
				nullToZero(album.salesPoint()),
				album.adult(),
				album.fixedPrice(),
				nullToZero(album.customerReviewRank()),
				album.subInfo(),
				used,
				V1AlbumMapper.reviewSummary(reviews));
	}

	AladinMusicReleaseItem aladinAlbum(Long aladinItemId) {
		AladinMusicReleaseResponse response = aladinAlbumClient.fetchAlbumDetail(aladinItemId);
		if (response == null || response.items().isEmpty()) {
			throw new V1ApiException(HttpStatus.NOT_FOUND, "ALBUM_NOT_FOUND", "Album not found");
		}
		AladinMusicReleaseItem item = response.items().get(0);
		if (item.itemId() == null || !item.itemId().equals(aladinItemId)) {
			throw new V1ApiException(HttpStatus.NOT_FOUND, "ALBUM_NOT_FOUND", "Album not found");
		}
		return item;
	}

	private AlbumUsedInfoResponse usedInfo(Long aladinItemId) {
		AladinUsedMusicResponse response = aladinUsedMusicClient.fetchUsedMusicDetail(aladinItemId);
		AladinUsedMusicItem item = response == null || response.items().isEmpty()
				? null
				: response.items().get(0);
		if (item == null || item.itemId() == null || !item.itemId().equals(aladinItemId)) {
			return new AlbumUsedInfoResponse(0, 0, null, null);
		}
		return new AlbumUsedInfoResponse(
				nullToZero(item.priceSales()),
				nullToZero(item.priceStandard()),
				item.usedType(),
				item.subInfo());
	}

	private static AlbumResponse toAlbumResponse(AladinMusicReleaseItem item) {
		return new AlbumResponse(
				item.itemId(),
				nullToEmpty(item.title()),
				nullToEmpty(item.author()),
				mediaType(item),
				item.pubDate(),
				item.cover(),
				item.link(),
				item.publisher(),
				item.categoryName(),
				nullToZero(item.priceSales()),
				nullToZero(item.priceStandard()));
	}

	private static String searchQuery(String query, String artist) {
		if (artist == null || artist.isBlank()) {
			return query;
		}
		return query + " " + artist;
	}

	private static void validateSearchParameters(int limit, int offset) {
		if (limit < 1 || limit > 50) {
			throw new IllegalArgumentException("limit must be between 1 and 50");
		}
		if (offset < 0 || offset > 199) {
			throw new IllegalArgumentException("offset must be between 0 and 199");
		}
	}

	private static MediaType mediaType(AladinMusicReleaseItem item) {
		AladinMusicReleaseType type = AladinMusicReleaseType.fromTitle(item.title());
		if (type == AladinMusicReleaseType.LP) {
			return MediaType.LP;
		}
		if (type == AladinMusicReleaseType.CD) {
			return MediaType.CD;
		}
		return MediaType.ETC;
	}

	private static int nullToZero(Integer value) {
		return value == null ? 0 : value;
	}

	private static String nullToEmpty(String value) {
		return value == null ? "" : value;
	}
}
