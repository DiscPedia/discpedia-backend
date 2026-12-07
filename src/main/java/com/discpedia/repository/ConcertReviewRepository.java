package com.discpedia.repository;

import com.discpedia.entity.ConcertReviewEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConcertReviewRepository extends JpaRepository<ConcertReviewEntity, Long> {

	Optional<ConcertReviewEntity> findByConcertRecordIdAndConcertRecordUserId(long concertRecordId, long userId);

	List<ConcertReviewEntity> findByConcertRecordIdIn(Collection<Long> concertRecordIds);

	long deleteByConcertRecordId(long concertRecordId);

	@Modifying
	@Query("""
			delete from ConcertReviewEntity v
			where v.concertRecord.id in (select r.id from ConcertRecordEntity r where r.user.id = :userId)
			""")
	int deleteAllForUser(@Param("userId") long userId);
}
