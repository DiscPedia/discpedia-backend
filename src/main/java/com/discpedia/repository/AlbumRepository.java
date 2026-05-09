package com.discpedia.repository;

import com.discpedia.dto.v1.ApiEnums.AlbumStatus;
import com.discpedia.dto.v1.ApiEnums.Genre;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.AlbumEntity;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AlbumRepository extends JpaRepository<AlbumEntity, Long> {

	@Query("""
			select a
			from AlbumEntity a join fetch a.artist
			where (:q is null
				or lower(a.title) like lower(concat('%', :q, '%'))
				or lower(a.artist.name) like lower(concat('%', :q, '%')))
				and (:mediaType is null or a.mediaType = :mediaType)
				and (:genre is null or a.genre = :genre)
				and (:status is null or a.status = :status)
			""")
	Page<AlbumEntity> search(
			@Param("q") String q,
			@Param("mediaType") MediaType mediaType,
			@Param("genre") Genre genre,
			@Param("status") AlbumStatus status,
			Pageable pageable);

	@Query("select a from AlbumEntity a join fetch a.artist where a.id = :id")
	java.util.Optional<AlbumEntity> findByIdWithArtist(@Param("id") Long id);

	@Query("select a from AlbumEntity a join fetch a.artist order by a.releaseDate desc nulls last, a.id desc")
	List<AlbumEntity> findRecent(Pageable pageable);
}
