package com.discpedia.repository;

import com.discpedia.entity.ConcertSetlistTrackEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConcertSetlistTrackRepository extends JpaRepository<ConcertSetlistTrackEntity, Long> {

	List<ConcertSetlistTrackEntity> findByConcertRecordIdAndConcertRecordUserIdOrderByTrackOrderAsc(
			long concertRecordId, long userId);

	long deleteByConcertRecordId(long concertRecordId);
}
