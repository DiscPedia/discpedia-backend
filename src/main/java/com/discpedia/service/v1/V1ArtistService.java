package com.discpedia.service.v1;

import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1ArtistDtos.ArtistSearchItemResponse;
import com.discpedia.dto.v1.V1ArtistDtos.FavoriteArtistResponse;
import com.discpedia.dto.v1.V1ArtistDtos.UpdateFavoriteArtistsRequest;
import com.discpedia.dto.v1.V1ArtistDtos.UpdateFavoriteArtistsResponse;
import com.discpedia.entity.ArtistEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.entity.UserFavoriteArtistEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.ArtistRepository;
import com.discpedia.repository.UserFavoriteArtistRepository;
import com.discpedia.repository.UserRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1ArtistService {

	private final ArtistRepository artistRepository;
	private final UserFavoriteArtistRepository favoriteArtistRepository;
	private final UserRepository userRepository;

	@Transactional(readOnly = true)
	public PageResponse<ArtistSearchItemResponse> search(Long userId, String q, int page, int size) {
		Set<Long> selectedIds = favoriteArtistRepository.findByUserIdWithArtist(userId).stream()
				.map(favorite -> favorite.getArtist().getId())
				.collect(java.util.stream.Collectors.toSet());
		return V1PageSupport.toResponse(
				artistRepository.search(blankToNull(q), V1PageSupport.pageRequest(page, size, "name,asc")),
				artist -> new ArtistSearchItemResponse(
						artist.getId(),
						artist.getName(),
						artist.getDisplayName(),
						artist.getInitial(),
						selectedIds.contains(artist.getId())));
	}

	@Transactional(readOnly = true)
	public List<FavoriteArtistResponse> favoriteArtists(Long userId) {
		return favoriteArtistRepository.findByUserIdWithArtist(userId).stream()
				.map(UserFavoriteArtistEntity::getArtist)
				.map(V1ArtistService::toFavoriteResponse)
				.toList();
	}

	@Transactional
	public UpdateFavoriteArtistsResponse updateFavoriteArtists(Long userId, UpdateFavoriteArtistsRequest request) {
		UserEntity user = userRepository.findById(userId)
				.orElseThrow(() -> notFound("USER_NOT_FOUND", "User not found"));
		List<Long> ids = request.artistIds().stream().distinct().toList();
		List<ArtistEntity> artists = artistRepository.findAllById(ids);
		if (artists.size() != new HashSet<>(ids).size()) {
			throw notFound("ARTIST_NOT_FOUND", "Artist not found");
		}
		favoriteArtistRepository.deleteByUserId(userId);
		favoriteArtistRepository.saveAll(artists.stream()
				.map(artist -> UserFavoriteArtistEntity.create(user, artist))
				.toList());
		if (request.completeOnboarding()) {
			user.completeOnboarding();
		}
		return new UpdateFavoriteArtistsResponse(artists.stream()
				.map(V1ArtistService::toFavoriteResponse)
				.toList(), user.isOnboardingCompleted());
	}

	private static FavoriteArtistResponse toFavoriteResponse(ArtistEntity artist) {
		return new FavoriteArtistResponse(artist.getId(), artist.getName(), artist.getInitial());
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}

	private static V1ApiException notFound(String code, String message) {
		return new V1ApiException(HttpStatus.NOT_FOUND, code, message);
	}
}
