package com.discpedia.repository;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.CollectionItemEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CollectionItemRepository extends JpaRepository<CollectionItemEntity, Long> {

	@Query("""
			select c
			from CollectionItemEntity c join fetch c.album a join fetch a.artist
			where c.user.id = :userId
				and (:mediaType is null or a.mediaType = :mediaType)
				and (:status is null or c.status = :status)
				and (:q is null or lower(a.title) like lower(concat('%', :q, '%'))
					or lower(a.artist.name) like lower(concat('%', :q, '%')))
			""")
	Page<CollectionItemEntity> searchByUser(
			@Param("userId") Long userId,
			@Param("mediaType") MediaType mediaType,
			@Param("status") CollectionStatus status,
			@Param("q") String q,
			Pageable pageable);

	@Query("select c from CollectionItemEntity c join fetch c.album a join fetch a.artist where c.id = :id and c.user.id = :userId")
	Optional<CollectionItemEntity> findOwnedDetail(@Param("id") Long id, @Param("userId") Long userId);

	Optional<CollectionItemEntity> findByUserIdAndAlbumId(Long userId, Long albumId);

	@Query("select c from CollectionItemEntity c join fetch c.album a join fetch a.artist where a.id = :albumId")
	List<CollectionItemEntity> findByAlbumIdWithAlbum(@Param("albumId") Long albumId);

	@Query("select c from CollectionItemEntity c join fetch c.album a join fetch a.artist order by c.updatedAt desc")
	List<CollectionItemEntity> findRecentWithAlbum(Pageable pageable);

	List<CollectionItemEntity> findByUserId(Long userId);

	long countByUserId(Long userId);

	long countByUserIdAndStatus(Long userId, CollectionStatus status);
}
