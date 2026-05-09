package com.discpedia.service.v1;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionAlbumDetailResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionAlbumResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionCountsResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionCreatedResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionItemDetailResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionItemResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionMarketValueResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionSummaryResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CreateCollectionRequest;
import com.discpedia.entity.AlbumEntity;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.AlbumRepository;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1CollectionService {

	private final CollectionItemRepository collectionItemRepository;
	private final AlbumRepository albumRepository;
	private final UserRepository userRepository;

	@Transactional(readOnly = true)
	public CollectionSummaryResponse summary(Long userId) {
		List<CollectionItemEntity> items = collectionItemRepository.findByUserId(userId);
		int totalValue = items.stream().mapToInt(CollectionItemEntity::getCurrentEstimatedPrice).sum();
		int lp = (int) items.stream().filter(item -> item.getAlbum().getMediaType() == MediaType.LP).count();
		int cd = (int) items.stream().filter(item -> item.getAlbum().getMediaType() == MediaType.CD).count();
		int etc = (int) items.stream().filter(item -> item.getAlbum().getMediaType() == MediaType.ETC).count();
		int wishlist = (int) items.stream().filter(item -> item.getStatus() == CollectionStatus.WISHLIST).count();
		return new CollectionSummaryResponse(totalValue, new CollectionCountsResponse(items.size(), lp, cd, wishlist, etc));
	}

	@Transactional(readOnly = true)
	public PageResponse<CollectionItemResponse> collections(
			Long userId,
			MediaType mediaType,
			CollectionStatus status,
			String q,
			int page,
			int size,
			String sort) {
		return V1PageSupport.toResponse(
				collectionItemRepository.searchByUser(
						userId,
						mediaType,
						status,
						blankToNull(q),
						V1PageSupport.pageRequest(page, size, sort)),
				V1CollectionService::toItemResponse);
	}

	@Transactional
	public CollectionCreatedResponse create(Long userId, CreateCollectionRequest request) {
		UserEntity user = userRepository.findById(userId)
				.orElseThrow(() -> notFound("USER_NOT_FOUND", "User not found"));
		AlbumEntity album = albumRepository.findByIdWithArtist(request.albumId())
				.orElseThrow(() -> notFound("ALBUM_NOT_FOUND", "Album not found"));
		CollectionItemEntity saved = collectionItemRepository.save(CollectionItemEntity.create(
				user,
				album,
				request.status(),
				request.condition(),
				request.purchasePrice(),
				request.purchaseDate(),
				request.purchasePlace(),
				request.memo()));
		return new CollectionCreatedResponse(saved.getId());
	}

	@Transactional(readOnly = true)
	public CollectionItemDetailResponse detail(Long userId, Long collectionItemId) {
		return toDetail(findOwned(collectionItemId, userId));
	}

	@Transactional
	public CollectionItemDetailResponse update(Long userId, Long collectionItemId, CreateCollectionRequest request) {
		CollectionItemEntity item = findOwned(collectionItemId, userId);
		if (!item.getAlbum().getId().equals(request.albumId())) {
			throw new V1ApiException(HttpStatus.BAD_REQUEST, "ALBUM_MISMATCH", "Collection item album cannot be changed");
		}
		item.update(
				request.status(),
				request.condition(),
				request.purchasePrice(),
				request.purchaseDate(),
				request.purchasePlace(),
				request.memo());
		return toDetail(item);
	}

	@Transactional
	public void delete(Long userId, Long collectionItemId) {
		CollectionItemEntity item = findOwned(collectionItemId, userId);
		collectionItemRepository.delete(item);
	}

	private CollectionItemEntity findOwned(Long id, Long userId) {
		return collectionItemRepository.findOwnedDetail(id, userId)
				.orElseThrow(() -> notFound("COLLECTION_ITEM_NOT_FOUND", "Collection item not found"));
	}

	private static CollectionItemResponse toItemResponse(CollectionItemEntity item) {
		AlbumEntity album = item.getAlbum();
		return new CollectionItemResponse(
				item.getId(),
				new CollectionAlbumResponse(
						album.getId(),
						album.getTitle(),
						album.getArtist().getName(),
						album.getReleaseDate(),
						album.getMediaType(),
						album.getCoverImageUrl()),
				item.getStatus(),
				item.getCondition(),
				item.getPurchasePrice(),
				item.getCurrentEstimatedPrice(),
				changeRate(item),
				item.getCurrentEstimatedPrice() - item.getPurchasePrice());
	}

	private static CollectionItemDetailResponse toDetail(CollectionItemEntity item) {
		AlbumEntity album = item.getAlbum();
		return new CollectionItemDetailResponse(
				item.getId(),
				new CollectionAlbumDetailResponse(
						album.getId(),
						album.getTitle(),
						album.getArtist().getName(),
						album.getReleaseDate(),
						album.getMediaType(),
						album.getCategoryPath(),
						album.getCoverImageUrl(),
						album.getListPrice()),
				item.getStatus(),
				item.getCondition(),
				item.getPurchasePrice(),
				item.getPurchaseDate(),
				item.getPurchasePlace(),
				item.getMemo(),
				new CollectionMarketValueResponse(
						item.getCurrentEstimatedPrice(),
						changeRate(item),
						item.getCurrentEstimatedPrice() - item.getPurchasePrice()));
	}

	private static double changeRate(CollectionItemEntity item) {
		if (item.getPurchasePrice() == 0) {
			return 0.0;
		}
		double rate = ((double) item.getCurrentEstimatedPrice() - item.getPurchasePrice()) / item.getPurchasePrice() * 100.0;
		return BigDecimal.valueOf(rate).setScale(1, RoundingMode.HALF_UP).doubleValue();
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}

	private static V1ApiException notFound(String code, String message) {
		return new V1ApiException(HttpStatus.NOT_FOUND, code, message);
	}
}
