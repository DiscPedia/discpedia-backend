package com.discpedia.service.v1;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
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
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.service.catalog.CatalogAlbum;
import com.discpedia.service.catalog.CatalogClient;
import com.discpedia.service.portfolio.CollectionValuationService;
import com.discpedia.service.portfolio.CollectionValuationService.MarketValue;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1CollectionService {

	private final CollectionItemRepository collectionItemRepository;
	private final CatalogClient catalog;
	private final CollectionValuationService valuation;
	private final V1PortfolioService portfolio;

	@Transactional(readOnly = true)
	public CollectionSummaryResponse summary(Long userId) {
		List<CollectionItemEntity> items = collectionItemRepository.findByUserId(userId);
		List<CollectionItemEntity> owned = items.stream().filter(item -> item.getStatus() == CollectionStatus.OWNED).toList();
		Map<Long, Integer> prices = valuation.prices(owned);
		long totalValue = owned.stream().mapToLong(item -> valuation.price(item, prices)).sum();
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
		var items = collectionItemRepository.searchByUser(
				userId,
				mediaType,
				status,
				blankToNull(q),
				V1PageSupport.pageRequest(page, size, sort));
		var values = valuation.marketValues(items.getContent());
		return V1PageSupport.toResponse(items, item -> toItemResponse(item, marketValue(item, values)));
	}

	@Transactional
	public CollectionCreatedResponse create(Long userId, CreateCollectionRequest request) {
		var album = catalog.findCollectionAlbum(request.aladinItemId())
				.orElseThrow(() -> notFound("ALADIN_ITEM_NOT_FOUND", "Album not found"));
		UserEntity user = portfolio.lockUser(userId);
		var saved = saveItem(user, album, request);
		portfolio.recordCurrent(userId);
		return new CollectionCreatedResponse(saved.getId());
	}

	@Transactional
	public void addToWishlist(long userId, CatalogAlbum album) {
		UserEntity user = portfolio.lockUser(userId);
		if (!collectionItemRepository.existsByUserIdAndAladinItemIdAndStatus(userId, album.id(), CollectionStatus.WISHLIST)) {
			saveItem(user, album, new CreateCollectionRequest(album.id(), CollectionStatus.WISHLIST, AlbumCondition.NEW,
					0, null, null, null));
		}
	}

	private CollectionItemEntity saveItem(UserEntity user, CatalogAlbum album, CreateCollectionRequest request) {
		CollectionItemEntity saved = collectionItemRepository.save(CollectionItemEntity.create(
				user,
				album.id(),
				album.title(),
				album.artist(),
				album.releaseDate(),
				album.mediaType(),
				album.categoryName(),
				album.coverUrl(),
				album.listPrice(),
				album.salePrice(),
				request.status(),
				request.condition(),
				request.purchasePrice(),
				request.purchaseDate(),
				request.purchasePlace(),
				request.memo()));
		saved.classifyGenre(album.categoryId());
		return saved;
	}

	@Transactional(readOnly = true)
	public CollectionItemDetailResponse detail(Long userId, Long collectionItemId) {
		return valuedDetail(findOwned(collectionItemId, userId));
	}

	@Transactional
	public CollectionItemDetailResponse update(Long userId, Long collectionItemId, CreateCollectionRequest request) {
		portfolio.lockUser(userId);
		CollectionItemEntity item = findOwned(collectionItemId, userId);
		if (!item.getAladinItemId().equals(request.aladinItemId())) {
			throw new V1ApiException(
					HttpStatus.BAD_REQUEST,
					"ALADIN_ITEM_MISMATCH",
					"Collection item album cannot be changed");
		}
		item.update(
				request.status(),
				request.condition(),
				request.purchasePrice(),
				request.purchaseDate(),
				request.purchasePlace(),
				request.memo());
		portfolio.recordCurrent(userId);
		return valuedDetail(item);
	}

	@Transactional
	public void delete(Long userId, Long collectionItemId) {
		portfolio.lockUser(userId);
		CollectionItemEntity item = findOwned(collectionItemId, userId);
		collectionItemRepository.delete(item);
		portfolio.recordCurrent(userId);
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

	private CollectionItemDetailResponse valuedDetail(CollectionItemEntity item) {
		return toDetail(item, marketValue(item, valuation.marketValues(List.of(item))));
	}

	private static CollectionItemResponse toItemResponse(CollectionItemEntity item, MarketValue value) {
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
				value.price(),
				value.changeRate(),
				value.changeAmount());
	}

	private static MarketValue marketValue(CollectionItemEntity item, Map<Long, MarketValue> values) {
		return values.getOrDefault(item.getAladinItemId(), new MarketValue(item.getCurrentEstimatedPrice(), null));
	}

	private static CollectionItemDetailResponse toDetail(CollectionItemEntity item, MarketValue value) {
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
						value.price(),
						value.changeRate(),
						value.changeAmount()));
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}

	private static V1ApiException notFound(String code, String message) {
		return new V1ApiException(HttpStatus.NOT_FOUND, code, message);
	}
}
