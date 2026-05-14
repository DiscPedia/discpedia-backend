package com.discpedia.service.v1;

import com.discpedia.dto.v1.V1ArtistDtos.FavoriteArtistResponse;
import com.discpedia.dto.v1.V1ArtistDtos.ArtistSearchResponse;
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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
	public ArtistSearchResponse searchArtists(String query, int limit, int offset) {
		if (limit < 1 || limit > 50) {
			throw new IllegalArgumentException("limit must be between 1 and 50");
		}
		if (offset < 0 || offset > 1000) {
			throw new IllegalArgumentException("offset must be between 0 and 1000");
		}
		String normalizedQuery = normalizeQuery(query);
		PageRequest pageRequest = PageRequest.of(
				offset / limit,
				limit,
				Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id")));
		var page = artistRepository.search(
				normalizedQuery,
				pageRequest);
		return new ArtistSearchResponse(
				limit,
				offset,
				page.getTotalElements(),
				page.stream().map(V1ArtistService::toFavoriteResponse).toList());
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

	private static String normalizeQuery(String query) {
		if (query == null || query.isBlank()) {
			return null;
		}
		return query.trim();
	}

	private static V1ApiException notFound(String code, String message) {
		return new V1ApiException(HttpStatus.NOT_FOUND, code, message);
	}
}
