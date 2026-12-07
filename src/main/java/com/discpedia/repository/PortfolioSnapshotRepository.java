package com.discpedia.repository;

import com.discpedia.entity.PortfolioSnapshotEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PortfolioSnapshotRepository extends JpaRepository<PortfolioSnapshotEntity, Long> {

	Optional<PortfolioSnapshotEntity> findByUserIdAndSnapshotDate(Long userId, LocalDate date);

	List<PortfolioSnapshotEntity> findByUserIdAndSnapshotDateBetweenOrderBySnapshotDateAsc(
			Long userId, LocalDate start, LocalDate end);

	Optional<PortfolioSnapshotEntity> findFirstByUserIdAndSnapshotDateBetweenOrderBySnapshotDateDesc(
			Long userId, LocalDate start, LocalDate end);

	@Query("select distinct s.user.id from PortfolioSnapshotEntity s order by s.user.id")
	List<Long> findTrackedUserIds();

	@Modifying
	@Query("delete from PortfolioSnapshotEntity s where s.user.id = :userId")
	int deleteAllForUser(@Param("userId") long userId);
}
