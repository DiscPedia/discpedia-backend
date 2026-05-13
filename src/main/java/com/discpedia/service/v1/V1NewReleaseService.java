package com.discpedia.service.v1;

import com.discpedia.dto.aladin.AladinMusicReleaseItem;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1NewReleaseDtos.NewReleaseDetailResponse;
import com.discpedia.dto.v1.V1NewReleaseDtos.NewReleaseResponse;
import com.discpedia.entity.AladinMusicReleaseEntity;
import com.discpedia.entity.AladinMusicReleaseType;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.AladinMusicReleaseRepository;
import com.discpedia.service.aladin.AladinMusicReleaseClient;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1NewReleaseService {

	private final AladinMusicReleaseRepository repository;
	private final AladinMusicReleaseClient aladinMusicReleaseClient;

	@Transactional(readOnly = true)
	public PageResponse<NewReleaseResponse> newReleases(int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 50);
		Page<AladinMusicReleaseEntity> releases =
				repository.findAllByOrderByCreatedAtDescIdDesc(PageRequest.of(safePage, safeSize));
		return new PageResponse<>(
				releases.stream().map(V1NewReleaseService::toResponse).toList(),
				safePage,
				safeSize,
				releases.getTotalElements(),
				releases.getTotalPages(),
				releases.hasNext());
	}

	public NewReleaseDetailResponse newRelease(long aladinItemId) {
		AladinMusicReleaseResponse response = aladinMusicReleaseClient.fetchMusicReleaseDetail(aladinItemId);
		AladinMusicReleaseItem item = response == null || response.items().isEmpty()
				? null
				: response.items().get(0);
		if (item == null) {
			throw new V1ApiException(HttpStatus.NOT_FOUND, "NEW_RELEASE_NOT_FOUND", "New release not found");
		}
		return toDetailResponse(item);
	}

	private static NewReleaseResponse toResponse(AladinMusicReleaseEntity release) {
		return new NewReleaseResponse(
				release.getId(),
				release.getItemId(),
				release.getTitle(),
				nullToEmpty(release.getAuthor()),
				mediaType(release),
				release.getPubDate(),
				nullToZero(release.getPriceSales()),
				nullToZero(release.getPriceStandard()),
				release.getCover(),
				release.getLink(),
				release.getCategoryName(),
				release.getPublisher());
	}

	private static MediaType mediaType(AladinMusicReleaseEntity release) {
		if (release.getType() == AladinMusicReleaseType.LP) {
			return MediaType.LP;
		}
		if (release.getType() == AladinMusicReleaseType.CD) {
			return MediaType.CD;
		}
		return MediaType.ETC;
	}

	private static NewReleaseDetailResponse toDetailResponse(AladinMusicReleaseItem item) {
		return new NewReleaseDetailResponse(
				item.itemId(),
				item.title(),
				nullToEmpty(item.author()),
				mediaType(item),
				nullToZero(item.priceSales()),
				nullToZero(item.priceStandard()),
				item.cover(),
				item.link(),
				item.categoryName(),
				item.publisher(),
				item.description(),
				item.pubDate(),
				item.isbn(),
				item.isbn13(),
				item.mallType(),
				item.stockStatus(),
				nullToZero(item.mileage()),
				nullToZero(item.salesPoint()),
				item.adult(),
				item.fixedPrice(),
				nullToZero(item.customerReviewRank()),
				item.subInfo());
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
