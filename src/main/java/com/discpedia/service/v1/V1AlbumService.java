package com.discpedia.service.v1;

import com.discpedia.dto.v1.V1AlbumDtos.AlbumDetailResponse;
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

	private static java.util.List<String> specifications(String value) {
		if (value == null || value.isBlank()) {
			return java.util.List.of();
		}
		return Arrays.stream(value.split("\\n"))
				.filter(line -> !line.isBlank())
				.toList();
	}
}
