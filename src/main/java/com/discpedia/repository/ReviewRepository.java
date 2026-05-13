package com.discpedia.repository;

import com.discpedia.entity.ReviewEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {

	@Query("select r from ReviewEntity r join fetch r.user where r.spotifyAlbumId = :spotifyAlbumId")
	Page<ReviewEntity> findBySpotifyAlbumIdWithUser(@Param("spotifyAlbumId") String spotifyAlbumId, Pageable pageable);

	@Query("select r from ReviewEntity r where r.user.id = :userId")
	Page<ReviewEntity> findByUserId(@Param("userId") Long userId, Pageable pageable);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from ReviewEntity r where r.id = :reviewId")
	Optional<ReviewEntity> findByIdForUpdate(@Param("reviewId") Long reviewId);

	Optional<ReviewEntity> findByUserIdAndSpotifyAlbumId(Long userId, String spotifyAlbumId);

	boolean existsByUserIdAndSpotifyAlbumId(Long userId, String spotifyAlbumId);

	long countByUserId(Long userId);

	@Query("select avg(r.rating) from ReviewEntity r where r.spotifyAlbumId = :spotifyAlbumId")
	Double averageRatingBySpotifyAlbumId(@Param("spotifyAlbumId") String spotifyAlbumId);

	long countBySpotifyAlbumId(String spotifyAlbumId);

	List<ReviewEntity> findBySpotifyAlbumId(String spotifyAlbumId);

	@Query("select r from ReviewEntity r join fetch r.user order by r.likeCount desc, r.createdAt desc")
	List<ReviewEntity> findTrending(Pageable pageable);
}
