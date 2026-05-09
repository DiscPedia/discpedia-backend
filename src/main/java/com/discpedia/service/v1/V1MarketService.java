package com.discpedia.service.v1;

import com.discpedia.dto.v1.ApiEnums.Genre;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumResponse;
import com.discpedia.dto.v1.V1MarketDtos.MarketAlbumSummaryResponse;
import com.discpedia.entity.AlbumEntity;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.AlbumRepository;
import com.discpedia.repository.CollectionItemRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1MarketService {

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	private final AlbumRepository albumRepository;
	private final CollectionItemRepository collectionItemRepository;

	@Transactional(readOnly = true)
	public PageResponse<MarketAlbumResponse> marketAlbums(
			String q,
			MediaType mediaType,
			Genre genre,
			int page,
			int size,
			String sort) {
		Page<AlbumEntity> albums = albumRepository.search(
				blankToNull(q),
				mediaType,
				genre,
				null,
				V1PageSupport.pageRequest(page, size, sort));
		return V1PageSupport.toResponse(new PageImpl<>(
				albums.getContent().stream()
						.filter(album -> !marketItems(album.getId()).isEmpty())
						.toList(),
				albums.getPageable(),
				albums.getTotalElements()), this::toMarketAlbum);
	}

	@Transactional(readOnly = true)
	public MarketAlbumSummaryResponse summary(Long albumId) {
		AlbumEntity album = albumRepository.findByIdWithArtist(albumId)
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ALBUM_NOT_FOUND", "Album not found"));
		var items = marketItems(albumId);
		int lowest = items.stream()
				.mapToInt(CollectionItemEntity::getCurrentEstimatedPrice)
				.min()
				.orElse(album.getSalePrice());
		int average = items.isEmpty()
				? album.getSalePrice()
				: (int) Math.round(items.stream().mapToInt(CollectionItemEntity::getCurrentEstimatedPrice).average().orElse(0));
		LocalDateTime updatedAt = items.stream()
				.map(CollectionItemEntity::getUpdatedAt)
				.max(Comparator.naturalOrder())
				.map(instant -> LocalDateTime.ofInstant(instant, SEOUL))
				.orElse(LocalDateTime.now(SEOUL));
		return new MarketAlbumSummaryResponse(albumId, lowest, items.size(), average, updatedAt);
	}

	private MarketAlbumResponse toMarketAlbum(AlbumEntity album) {
		var items = marketItems(album.getId());
		int lowest = items.stream()
				.mapToInt(CollectionItemEntity::getCurrentEstimatedPrice)
				.min()
				.orElse(album.getSalePrice());
		return new MarketAlbumResponse(
				album.getId(),
				album.getTitle(),
				album.getArtist().getName(),
				album.getMediaType(),
				album.getCoverImageUrl(),
				lowest,
				items.size());
	}

	private java.util.List<CollectionItemEntity> marketItems(Long albumId) {
		return collectionItemRepository.findByAlbumIdWithAlbum(albumId);
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}
}
