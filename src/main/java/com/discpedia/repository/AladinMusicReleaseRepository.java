package com.discpedia.repository;

import com.discpedia.entity.AladinMusicReleaseEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AladinMusicReleaseRepository extends JpaRepository<AladinMusicReleaseEntity, Long> {

	Optional<AladinMusicReleaseEntity> findFirstByLatestItemTrue();

	Page<AladinMusicReleaseEntity> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

	boolean existsByIsbn13(String isbn13);

	boolean existsByItemId(Long itemId);

	@Modifying
	@Query("update AladinMusicReleaseEntity release set release.latestItem = false where release.latestItem = true")
	void clearLatestItem();
}
