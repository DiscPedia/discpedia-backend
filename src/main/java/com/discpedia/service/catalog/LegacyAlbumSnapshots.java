package com.discpedia.service.catalog;

import com.discpedia.entity.AladinMusicReleaseEntity;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.repository.AladinMusicReleaseRepository;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.ReviewRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "yes24", matchIfMissing = true)
class LegacyAlbumSnapshots {

	private final AladinMusicReleaseRepository releases;
	private final CollectionItemRepository collections;
	private final ReviewRepository reviews;

	Optional<CatalogAlbum> findAlbum(long albumId) {
		return releases.findByItemId(albumId).map(LegacyAlbumSnapshots::fromRelease)
				.or(() -> collections.findFirstByAladinItemIdOrderByIdAsc(albumId).map(LegacyAlbumSnapshots::fromCollection))
				.or(() -> reviews.findFirstByAladinItemIdOrderByIdAsc(albumId).map(LegacyAlbumSnapshots::fromReview));
	}

	private static CatalogAlbum fromRelease(AladinMusicReleaseEntity item) {
		return new CatalogAlbum(item.getItemId(), item.getTitle(), item.getAuthor(),
				LegacyAladinCatalogClient.mediaType(item.getTitle()), item.getPubDate(), item.getCover(), item.getLink(),
				item.getPublisher(), item.getCategoryId(), item.getCategoryName(),
				LegacyAladinCatalogClient.price(item.getPriceSales()), LegacyAladinCatalogClient.price(item.getPriceStandard()),
				item.getDescription(), item.getIsbn(), item.getIsbn13(), item.getMallType(), null,
				0, 0, item.getAdult(), item.getFixedPrice(), 0, null);
	}

	private static CatalogAlbum fromCollection(CollectionItemEntity item) {
		return new CatalogAlbum(item.getAladinItemId(), item.getAlbumTitle(), item.getAlbumArtistName(),
				item.getAlbumMediaType(), item.getAlbumReleaseDate(), item.getAlbumCoverImageUrl(), null, null, null,
				item.getAlbumCategoryPath(), item.getAlbumSalePrice(), item.getAlbumListPrice(),
				null, null, null, null, null, 0, 0, null, null, 0, null);
	}

	private static CatalogAlbum fromReview(ReviewEntity item) {
		return new CatalogAlbum(item.getAladinItemId(), item.getAlbumTitle(), item.getAlbumArtistName(),
				LegacyAladinCatalogClient.mediaType(item.getAlbumTitle()), null, item.getAlbumCoverImageUrl(), null, null,
				null, null, 0, 0, null, null, null, null, null, 0, 0, null, null, 0, null);
	}
}
