package com.discpedia.repository;

import com.discpedia.entity.ConcertReviewEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConcertReviewRepository extends JpaRepository<ConcertReviewEntity, Long> {

	Optional<ConcertReviewEntity> findByConcertRecordIdAndConcertRecordUserId(long concertRecordId, long userId);

	long deleteByConcertRecordId(long concertRecordId);
}
