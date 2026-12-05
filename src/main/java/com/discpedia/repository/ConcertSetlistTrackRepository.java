package com.discpedia.repository;

import com.discpedia.entity.ConcertSetlistTrackEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConcertSetlistTrackRepository extends JpaRepository<ConcertSetlistTrackEntity, Long> {

	List<ConcertSetlistTrackEntity> findByConcertRecordIdAndConcertRecordUserIdOrderByTrackOrderAsc(
			long concertRecordId, long userId);

	@Query("""
			select track.concertRecord.id as concertRecordId, count(track) as trackCount
			from ConcertSetlistTrackEntity track
			where track.concertRecord.id in :concertRecordIds
			group by track.concertRecord.id
			""")
	List<TrackCount> countByConcertRecordIds(@Param("concertRecordIds") Collection<Long> concertRecordIds);

	long deleteByConcertRecordId(long concertRecordId);

	interface TrackCount {
		Long getConcertRecordId();
		long getTrackCount();
	}
}
