package com.discpedia.repository;

import com.discpedia.entity.ConcertSetlistTrackEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

	@Modifying
	@Query("""
			delete from ConcertSetlistTrackEntity t
			where t.concertRecord.id in (select r.id from ConcertRecordEntity r where r.user.id = :userId)
			""")
	int deleteAllForUser(@Param("userId") long userId);

	interface TrackCount {
		Long getConcertRecordId();
		long getTrackCount();
	}
}
