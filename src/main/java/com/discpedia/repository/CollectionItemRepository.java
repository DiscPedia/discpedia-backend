package com.discpedia.repository;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.CollectionItemEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CollectionItemRepository extends JpaRepository<CollectionItemEntity, Long> {

	@Query("""
			select c
			from CollectionItemEntity c
			where c.user.id = :userId
				and (:mediaType is null or c.albumMediaType = :mediaType)
				and (:status is null or c.status = :status)
				and (:q is null or lower(c.albumTitle) like lower(concat('%', :q, '%'))
					or lower(c.albumArtistName) like lower(concat('%', :q, '%')))
			""")
	Page<CollectionItemEntity> searchByUser(
			@Param("userId") Long userId,
			@Param("mediaType") MediaType mediaType,
			@Param("status") CollectionStatus status,
			@Param("q") String q,
			Pageable pageable);

	@Query("select c from CollectionItemEntity c where c.id = :id and c.user.id = :userId")
	Optional<CollectionItemEntity> findOwnedDetail(@Param("id") Long id, @Param("userId") Long userId);

	Optional<CollectionItemEntity> findFirstByAladinItemIdOrderByIdAsc(Long aladinItemId);

	Optional<CollectionItemEntity> findByUserIdAndAladinItemId(Long userId, Long aladinItemId);

	boolean existsByUserIdAndAladinItemIdAndStatus(Long userId, Long aladinItemId, CollectionStatus status);

	long deleteByUserIdAndAladinItemIdAndStatus(Long userId, Long aladinItemId, CollectionStatus status);

	@Query("select c from CollectionItemEntity c order by c.updatedAt desc")
	List<CollectionItemEntity> findRecent(Pageable pageable);

	List<CollectionItemEntity> findByUserId(Long userId);

	List<CollectionItemEntity> findByUserIdAndStatus(Long userId, CollectionStatus status);

	@Query("select c.aladinItemId from CollectionItemEntity c where c.user.id = :userId and c.status = :status")
	Set<Long> findAlbumIdsByUserIdAndStatus(@Param("userId") long userId, @Param("status") CollectionStatus status);

	@Query("select distinct c.aladinItemId from CollectionItemEntity c where c.status = :status order by c.aladinItemId")
	List<Long> findAlbumIdsByStatus(@Param("status") CollectionStatus status);

	@Query("""
			select c.user.id as userId, c.aladinItemId as albumId from CollectionItemEntity c
			where c.status = :status and c.aladinItemId in :albumIds
			""")
	List<AlbumSubscription> findAlbumSubscriptions(@Param("status") CollectionStatus status,
			@Param("albumIds") Collection<Long> albumIds);

	@Query("select distinct c.user.id from CollectionItemEntity c where c.status = :status order by c.user.id")
	List<Long> findUserIdsByStatus(@Param("status") CollectionStatus status);

	long countByUserId(Long userId);

	long countByUserIdAndStatus(Long userId, CollectionStatus status);

	@Modifying
	@Query("delete from CollectionItemEntity c where c.user.id = :userId")
	int deleteAllForUser(@Param("userId") long userId);

	interface AlbumSubscription {
		Long getUserId();

		Long getAlbumId();
	}
}
