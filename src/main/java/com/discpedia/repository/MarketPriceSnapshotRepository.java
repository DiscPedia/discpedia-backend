package com.discpedia.repository;

import com.discpedia.entity.MarketPriceSnapshotEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MarketPriceSnapshotRepository extends JpaRepository<MarketPriceSnapshotEntity, Long> {

	boolean existsByAladinItemIdAndSnapshotDate(Long albumId, LocalDate date);

	List<MarketPriceSnapshotEntity> findByAladinItemIdAndSnapshotDateBetweenOrderBySnapshotDateAsc(
			long albumId, LocalDate from, LocalDate to);

	Optional<MarketPriceSnapshotEntity> findByAladinItemIdAndSnapshotDate(long albumId, LocalDate date);

	Optional<MarketPriceSnapshotEntity> findFirstByAladinItemIdAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(
			long albumId, LocalDate date);

	Optional<MarketPriceSnapshotEntity>
			findFirstByAladinItemIdAndSnapshotDateLessThanAndRepresentativePriceIsNotNullOrderBySnapshotDateDesc(
					long albumId, LocalDate date);

	@Query("""
			select s from MarketPriceSnapshotEntity s
			where s.aladinItemId in :albumIds and s.snapshotDate <= :date and s.representativePrice is not null
				and (select count(n.id) from MarketPriceSnapshotEntity n
					where n.aladinItemId = s.aladinItemId and n.snapshotDate > s.snapshotDate
						and n.snapshotDate <= :date and n.representativePrice is not null) < 2
			order by s.aladinItemId, s.snapshotDate desc
			""")
	List<MarketPriceSnapshotEntity> findLatestTwoValidPrices(
			@Param("albumIds") List<Long> albumIds, @Param("date") LocalDate date);

	@Query("""
			select s from MarketPriceSnapshotEntity s
			where s.aladinItemId in :albumIds and s.snapshotDate <= :date
				and s.representativePrice is not null
				and not exists (
					select newer.id from MarketPriceSnapshotEntity newer
					where newer.aladinItemId = s.aladinItemId
						and newer.snapshotDate > s.snapshotDate and newer.snapshotDate <= :date
						and newer.representativePrice is not null
				)
			""")
	List<MarketPriceSnapshotEntity> findLatestValidPrices(
			@Param("albumIds") List<Long> albumIds, @Param("date") LocalDate date);
}
