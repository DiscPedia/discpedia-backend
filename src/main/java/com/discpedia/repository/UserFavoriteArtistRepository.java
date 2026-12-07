package com.discpedia.repository;

import com.discpedia.entity.UserFavoriteArtistEntity;
import com.discpedia.entity.UserFavoriteArtistId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserFavoriteArtistRepository extends JpaRepository<UserFavoriteArtistEntity, UserFavoriteArtistId> {

	@Query("select f from UserFavoriteArtistEntity f join fetch f.artist where f.user.id = :userId order by f.artist.name")
	List<UserFavoriteArtistEntity> findByUserIdWithArtist(@Param("userId") Long userId);

	@Query("""
			select f.user.id as userId, f.artist.name as name, f.artist.displayName as displayName
			from UserFavoriteArtistEntity f
			""")
	List<ArtistSubscription> findSubscriptions();

	void deleteByUserId(Long userId);

	boolean existsByUserIdAndArtistId(Long userId, Long artistId);

	@Modifying
	@Query("delete from UserFavoriteArtistEntity f where f.id.userId = :userId")
	int deleteAllForUser(@Param("userId") long userId);

	interface ArtistSubscription {
		Long getUserId();

		String getName();

		String getDisplayName();
	}
}
