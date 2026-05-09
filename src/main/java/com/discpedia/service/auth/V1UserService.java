package com.discpedia.service.auth;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.V1UserDtos.UpdateProfileRequest;
import com.discpedia.dto.v1.V1UserDtos.UserProfileResponse;
import com.discpedia.dto.v1.V1UserDtos.UserStatsResponse;
import com.discpedia.entity.UserEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.ReviewRepository;
import com.discpedia.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class V1UserService {

	private final UserRepository userRepository;
	private final CollectionItemRepository collectionItemRepository;
	private final ReviewRepository reviewRepository;

	@Transactional(readOnly = true)
	public UserProfileResponse getProfile(Long userId) {
		return toResponse(findUser(userId));
	}

	@Transactional
	public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
		UserEntity user = findUser(userId);
		user.updateClientProfile(request.nickname(), request.bio(), request.profileImageUrl());
		return toResponse(user);
	}

	private UserEntity findUser(Long userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new V1ApiException(
						HttpStatus.NOT_FOUND,
						"USER_NOT_FOUND",
						"User not found"));
	}

	private UserProfileResponse toResponse(UserEntity user) {
		return new UserProfileResponse(
				user.getId().toString(),
				user.getNickname(),
				user.getBio(),
				user.getProfileImageUrl(),
				user.getProvider().toUpperCase(),
				user.isOnboardingCompleted(),
				new UserStatsResponse(
						(int) collectionItemRepository.countByUserId(user.getId()),
						(int) collectionItemRepository.countByUserIdAndStatus(user.getId(), CollectionStatus.WISHLIST),
						(int) reviewRepository.countByUserId(user.getId())));
	}
}
