package com.discpedia.service.v1;

import com.discpedia.dto.v1.ApiEnums.AlbumSection;
import com.discpedia.dto.v1.ApiEnums.AlbumStatus;
import com.discpedia.dto.v1.ApiEnums.Genre;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumDetailResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumSummaryResponse;
import com.discpedia.entity.AlbumEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.AlbumRepository;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.ReviewRepository;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1AlbumService {

	private final AlbumRepository albumRepository;
	private final ReviewRepository reviewRepository;
	private final CollectionItemRepository collectionItemRepository;

	@Transactional(readOnly = true)
	public PageResponse<AlbumSummaryResponse> albums(
			String q,
			MediaType mediaType,
			Genre genre,
			AlbumStatus status,
			AlbumSection section,
			int page,
			int size,
			String sort) {
		AlbumStatus resolvedStatus = section == AlbumSection.NEW_RELEASES && status == null ? AlbumStatus.NEW : status;
		return V1PageSupport.toResponse(
				albumRepository.search(blankToNull(q), mediaType, genre, resolvedStatus, V1PageSupport.pageRequest(page, size, sort)),
				album -> V1AlbumMapper.toSummary(
						album,
						average(album.getId()),
						(int) reviewRepository.countByAlbumId(album.getId())));
	}

	@Transactional(readOnly = true)
	public AlbumDetailResponse album(Long userId, Long albumId) {
		AlbumEntity album = albumRepository.findByIdWithArtist(albumId)
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ALBUM_NOT_FOUND", "Album not found"));
		var reviews = reviewRepository.findByAlbumId(albumId);
		var marketItems = collectionItemRepository.findByAlbumIdWithAlbum(albumId);
		var collectionState = collectionItemRepository.findByUserIdAndAlbumId(userId, albumId).orElse(null);
		return new AlbumDetailResponse(
				album.getId(),
				album.getTitle(),
				V1AlbumMapper.toArtist(album),
				album.getReleaseDate(),
				album.getMediaType(),
				album.getGenre(),
				album.getCategoryPath(),
				album.getStatus(),
				album.getCoverImageUrl(),
				album.getListPrice(),
				album.getSalePrice(),
				specifications(album.getSpecifications()),
				V1AlbumMapper.reviewSummary(reviews),
				V1AlbumMapper.marketSummary(marketItems, album),
				V1AlbumMapper.collectionState(collectionState));
	}

	private double average(Long albumId) {
		Double average = reviewRepository.averageRatingByAlbumId(albumId);
		return average == null ? 0.0 : average;
	}

	private static java.util.List<String> specifications(String value) {
		if (value == null || value.isBlank()) {
			return java.util.List.of();
		}
		return Arrays.stream(value.split("\\n"))
				.filter(line -> !line.isBlank())
				.toList();
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}
}
