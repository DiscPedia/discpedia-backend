package com.discpedia.repository;

import com.discpedia.entity.ArtistEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ArtistRepository extends JpaRepository<ArtistEntity, Long> {

	@Query("""
			select a
			from ArtistEntity a
			where :q is null
				or lower(a.name) like lower(concat('%', :q, '%'))
				or lower(a.displayName) like lower(concat('%', :q, '%'))
			""")
	Page<ArtistEntity> search(@Param("q") String q, Pageable pageable);
}
