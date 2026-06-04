package com.discpedia.service.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(V1UserService.class)
class V1UserServiceTests {

	@Autowired
	private V1UserService userService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private CollectionItemRepository collectionItemRepository;

	@Test
	void findsAuthenticatedUserProfileWithZeroPhaseOneStats() {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"12345",
				"user@example.com",
				"OAuth Name",
				"https://example.com/oauth.png"));

		var profile = userService.getProfile(user.getId());

		assertThat(profile.userId()).isEqualTo(user.getId().toString());
		assertThat(profile.nickname()).isEqualTo("OAuth Name");
		assertThat(profile.profileImageUrl()).isEqualTo("https://example.com/oauth.png");
		assertThat(profile.provider()).isEqualTo("KAKAO");
		assertThat(profile.onboardingCompleted()).isFalse();
		assertThat(profile.stats().collectionCount()).isZero();
		assertThat(profile.stats().wishlistCount()).isZero();
		assertThat(profile.stats().reviewCount()).isZero();
	}

	@Test
	void countsOwnedCollectionsSeparatelyFromWishlistItems() {
		UserEntity user = userRepository.save(UserEntity.oauth(
				"kakao",
				"count-user",
				"count@example.com",
				"Count User",
				null));
		collectionItemRepository.save(collectionItem(user, 111L, CollectionStatus.OWNED));
		collectionItemRepository.save(collectionItem(user, 222L, CollectionStatus.WISHLIST));

		var profile = userService.getProfile(user.getId());

		assertThat(profile.stats().collectionCount()).isEqualTo(1);
		assertThat(profile.stats().wishlistCount()).isEqualTo(1);
	}

	private static CollectionItemEntity collectionItem(
			UserEntity user,
			Long aladinItemId,
			CollectionStatus status) {
		return CollectionItemEntity.create(
				user,
				aladinItemId,
				"Album " + aladinItemId,
				"Artist",
				"2026-06-01",
				MediaType.CD,
				"음반>가요>CD",
				"https://example.com/album.jpg",
				20000,
				18000,
				status,
				AlbumCondition.NEW,
				status == CollectionStatus.OWNED ? 18000 : 0,
				null,
				null,
				null);
	}

}
