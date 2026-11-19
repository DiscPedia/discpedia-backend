package com.discpedia.service.v1;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1NewReleaseDtos.NewReleaseResponse;
import com.discpedia.entity.AladinMusicReleaseEntity;
import com.discpedia.entity.AladinMusicReleaseType;
import com.discpedia.repository.AladinMusicReleaseRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "aladin")
public class V1NewReleaseService implements NewReleaseFeed {

	private final AladinMusicReleaseRepository repository;

	@Transactional(readOnly = true)
	public PageResponse<NewReleaseResponse> newReleases(int page, int size) {
		return newReleases(null, null, page, size);
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<NewReleaseResponse> newReleases(MediaType mediaType, MusicGenre genre, int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 50);
		PageRequest pageRequest = PageRequest.of(safePage, safeSize);
		Page<AladinMusicReleaseEntity> releases = findReleases(mediaType, genre, pageRequest);
		return new PageResponse<>(
				releases.stream().map(V1NewReleaseService::toResponse).toList(),
				safePage,
				safeSize,
				releases.getTotalElements(),
				releases.getTotalPages(),
				releases.hasNext());
	}

	private Page<AladinMusicReleaseEntity> findReleases(MediaType mediaType, MusicGenre genre, PageRequest pageRequest) {
		AladinMusicReleaseType releaseType = releaseType(mediaType);
		if (mediaType != null && releaseType == null) {
			return Page.empty(pageRequest);
		}
		if (genre == null) {
			if (releaseType == null) {
				return repository.findAllByOrderByCreatedAtDescIdDesc(pageRequest);
			}
			return repository.findAllByTypeOrderByCreatedAtDescIdDesc(releaseType, pageRequest);
		}
		if (genre.categoryIds().isEmpty()) {
			return new PageImpl<>(List.of(), pageRequest, 0);
		}
		if (releaseType == null) {
			return repository.findAllByCategoryIdInOrderByCreatedAtDescIdDesc(genre.categoryIds(), pageRequest);
		}
		return repository.findAllByTypeAndCategoryIdInOrderByCreatedAtDescIdDesc(
				releaseType,
				genre.categoryIds(),
				pageRequest);
	}

	private static AladinMusicReleaseType releaseType(MediaType mediaType) {
		if (mediaType == MediaType.LP) {
			return AladinMusicReleaseType.LP;
		}
		if (mediaType == MediaType.CD) {
			return AladinMusicReleaseType.CD;
		}
		return null;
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

	private static int nullToZero(Integer value) {
		return value == null ? 0 : value;
	}

	private static String nullToEmpty(String value) {
		return value == null ? "" : value;
	}
}
