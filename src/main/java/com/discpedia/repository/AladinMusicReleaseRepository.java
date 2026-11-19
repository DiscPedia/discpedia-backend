package com.discpedia.repository;

import com.discpedia.entity.AladinMusicReleaseEntity;
import com.discpedia.entity.AladinMusicReleaseType;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AladinMusicReleaseRepository extends JpaRepository<AladinMusicReleaseEntity, Long> {

	Optional<AladinMusicReleaseEntity> findByItemId(Long itemId);

	Optional<AladinMusicReleaseEntity> findFirstByLatestItemTrue();

	Page<AladinMusicReleaseEntity> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

	Page<AladinMusicReleaseEntity> findAllByTypeOrderByCreatedAtDescIdDesc(
			AladinMusicReleaseType type,
			Pageable pageable);

	Page<AladinMusicReleaseEntity> findAllByCategoryIdInOrderByCreatedAtDescIdDesc(
			Collection<Integer> categoryIds,
			Pageable pageable);

	Page<AladinMusicReleaseEntity> findAllByTypeAndCategoryIdInOrderByCreatedAtDescIdDesc(
			AladinMusicReleaseType type,
			Collection<Integer> categoryIds,
			Pageable pageable);

	boolean existsByIsbn13(String isbn13);

	boolean existsByItemId(Long itemId);

	@Modifying
	@Query("update AladinMusicReleaseEntity release set release.latestItem = false where release.latestItem = true")
	void clearLatestItem();
}
