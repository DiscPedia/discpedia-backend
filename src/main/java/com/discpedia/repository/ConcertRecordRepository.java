package com.discpedia.repository;

import com.discpedia.entity.ConcertRecordEntity;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConcertRecordRepository extends JpaRepository<ConcertRecordEntity, Long> {

	Page<ConcertRecordEntity> findByUserIdOrderByConcertDateDescIdDesc(long userId, Pageable pageable);

	Optional<ConcertRecordEntity> findByIdAndUserId(long id, long userId);

	boolean existsByUserIdAndConcertNameKeyAndConcertDateAndVenueKeyAndSessionKey(
			long userId, String concertNameKey, LocalDate concertDate, String venueKey, String sessionKey);

	boolean existsByUserIdAndConcertNameKeyAndConcertDateAndVenueKeyAndSessionKeyAndIdNot(
			long userId, String concertNameKey, LocalDate concertDate, String venueKey, String sessionKey, long id);

	@Modifying
	@Query("delete from ConcertRecordEntity r where r.user.id = :userId")
	int deleteAllForUser(@Param("userId") long userId);
}
