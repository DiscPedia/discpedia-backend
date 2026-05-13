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

	@Query("select r from ReviewEntity r join fetch r.user where r.album.id = :albumId")
	Page<ReviewEntity> findByAlbumIdWithUser(@Param("albumId") Long albumId, Pageable pageable);

	@Query("select r from ReviewEntity r join fetch r.album a join fetch a.artist where r.user.id = :userId")
	Page<ReviewEntity> findByUserIdWithAlbum(@Param("userId") Long userId, Pageable pageable);

	@Query("select r from ReviewEntity r join fetch r.album a join fetch a.artist where r.id = :reviewId")
	Optional<ReviewEntity> findByIdWithAlbum(@Param("reviewId") Long reviewId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from ReviewEntity r where r.id = :reviewId")
	Optional<ReviewEntity> findByIdForUpdate(@Param("reviewId") Long reviewId);

	Optional<ReviewEntity> findByUserIdAndAlbumId(Long userId, Long albumId);

	boolean existsByUserIdAndAlbumId(Long userId, Long albumId);

	long countByUserId(Long userId);

	@Query("select avg(r.rating) from ReviewEntity r where r.album.id = :albumId")
	Double averageRatingByAlbumId(@Param("albumId") Long albumId);

	long countByAlbumId(Long albumId);

	List<ReviewEntity> findByAlbumId(Long albumId);

	@Query("select r from ReviewEntity r join fetch r.user join fetch r.album a join fetch a.artist order by r.likeCount desc, r.createdAt desc")
	List<ReviewEntity> findTrending(Pageable pageable);
}
