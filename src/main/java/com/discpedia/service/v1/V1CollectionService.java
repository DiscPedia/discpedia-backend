package com.discpedia.service.v1;

import com.discpedia.dto.aladin.AladinMusicReleaseItem;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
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
import com.discpedia.entity.AladinMusicReleaseType;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.aladin.AladinMusicReleaseClient;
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
	private final AladinMusicReleaseClient aladinMusicReleaseClient;
	private final UserRepository userRepository;

	@Transactional(readOnly = true)
	public CollectionSummaryResponse summary(Long userId) {
		List<CollectionItemEntity> items = collectionItemRepository.findByUserId(userId);
		int totalValue = items.stream().mapToInt(CollectionItemEntity::getCurrentEstimatedPrice).sum();
		int lp = (int) items.stream().filter(item -> item.getAlbumMediaType() == MediaType.LP).count();
		int cd = (int) items.stream().filter(item -> item.getAlbumMediaType() == MediaType.CD).count();
		int etc = (int) items.stream().filter(item -> item.getAlbumMediaType() == MediaType.ETC).count();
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
		AladinMusicReleaseItem album = aladinItem(request.aladinItemId());
		CollectionItemEntity saved = collectionItemRepository.save(CollectionItemEntity.create(
				user,
				album.itemId(),
				nullToEmpty(album.title()),
				nullToEmpty(album.author()),
				album.pubDate(),
				mediaType(album),
				album.categoryName(),
				album.cover(),
				nullToZero(album.priceStandard()),
				nullToZero(album.priceSales()),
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
		if (!item.getAladinItemId().equals(request.aladinItemId())) {
			throw new V1ApiException(
					HttpStatus.BAD_REQUEST,
					"ALADIN_ITEM_MISMATCH",
					"Collection item Aladin item cannot be changed");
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

	@Transactional
	public void deleteWishlist(Long userId, Long aladinItemId) {
		collectionItemRepository.deleteByUserIdAndAladinItemIdAndStatus(
				userId,
				aladinItemId,
				CollectionStatus.WISHLIST);
	}

	private CollectionItemEntity findOwned(Long id, Long userId) {
		return collectionItemRepository.findOwnedDetail(id, userId)
				.orElseThrow(() -> notFound("COLLECTION_ITEM_NOT_FOUND", "Collection item not found"));
	}

	private static CollectionItemResponse toItemResponse(CollectionItemEntity item) {
		return new CollectionItemResponse(
				item.getId(),
				new CollectionAlbumResponse(
						item.getAladinItemId(),
						item.getAlbumTitle(),
						item.getAlbumArtistName(),
						item.getAlbumReleaseDate(),
						item.getAlbumMediaType(),
						item.getAlbumCoverImageUrl()),
				item.getStatus(),
				item.getCondition(),
				item.getPurchasePrice(),
				item.getCurrentEstimatedPrice(),
				changeRate(item),
				item.getCurrentEstimatedPrice() - item.getPurchasePrice());
	}

	private static CollectionItemDetailResponse toDetail(CollectionItemEntity item) {
		return new CollectionItemDetailResponse(
				item.getId(),
				new CollectionAlbumDetailResponse(
						item.getAladinItemId(),
						item.getAlbumTitle(),
						item.getAlbumArtistName(),
						item.getAlbumReleaseDate(),
						item.getAlbumMediaType(),
						item.getAlbumCategoryPath(),
						item.getAlbumCoverImageUrl(),
						item.getAlbumListPrice()),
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

	private AladinMusicReleaseItem aladinItem(Long aladinItemId) {
		AladinMusicReleaseResponse response = aladinMusicReleaseClient.fetchMusicReleaseDetail(aladinItemId);
		if (response == null || response.items().isEmpty()) {
			throw notFound("ALADIN_ITEM_NOT_FOUND", "Aladin item not found");
		}
		AladinMusicReleaseItem item = response.items().get(0);
		if (item.itemId() == null || !item.itemId().equals(aladinItemId)) {
			throw notFound("ALADIN_ITEM_NOT_FOUND", "Aladin item not found");
		}
		return item;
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

	private static V1ApiException notFound(String code, String message) {
		return new V1ApiException(HttpStatus.NOT_FOUND, code, message);
	}
}
