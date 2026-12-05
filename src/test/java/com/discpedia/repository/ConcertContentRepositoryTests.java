package com.discpedia.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.discpedia.dto.v1.P2ApiEnums.AttendanceStatus;
import com.discpedia.entity.ArtistEntity;
import com.discpedia.entity.ConcertRecordEntity;
import com.discpedia.entity.ConcertReviewEntity;
import com.discpedia.entity.ConcertSetlistTrackEntity;
import com.discpedia.entity.UserEntity;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class ConcertContentRepositoryTests {

	private static final Instant NOW = Instant.parse("2026-09-12T12:00:00Z");

	@Autowired
	private ConcertRecordRepository records;

	@Autowired
	private ConcertReviewRepository reviews;

	@Autowired
	private ConcertSetlistTrackRepository tracks;

	@Autowired
	private UserRepository users;

	@Autowired
	private ArtistRepository artists;

	@Autowired
	private EntityManager entityManager;

	@Test
	void keepsContentOnStatusChangeAndSupportsRecordDeletion() {
		UserEntity owner = users.save(UserEntity.oauth("kakao", "concert-content", null, "test", null));
		UserEntity other = users.save(UserEntity.oauth("kakao", "concert-content-other", null, "test", null));
		String artistName = "가".repeat(150);
		ArtistEntity artist = artists.save(ArtistEntity.create("concert-long-name", artistName, "ㄱ"));
		ConcertRecordEntity record = records.saveAndFlush(ConcertRecordEntity.create(owner, artist, null,
				"단독 공연", LocalDate.of(2026, 9, 12), null, null, AttendanceStatus.ATTENDED,
				"올림픽홀", null, null, NOW));
		long id = record.getId();
		reviews.save(ConcertReviewEntity.create(record, 5, "좋은 공연", NOW));
		tracks.saveAll(List.of(
				ConcertSetlistTrackEntity.create(record, 2, "두 번째 곡", null, true, null),
				ConcertSetlistTrackEntity.create(record, 1, "첫 번째 곡", null, false, null)));
		entityManager.flush();
		entityManager.clear();

		ConcertRecordEntity saved = records.findByIdAndUserId(id, owner.getId()).orElseThrow();
		saved.update(saved.getConcertName(), saved.getConcertDate(), saved.getStartTime(),
				saved.getSessionLabel(), AttendanceStatus.PLANNED, saved.getVenue(),
				saved.getSeat(), saved.getPosterImageUrl(), NOW.plusSeconds(60));
		entityManager.flush();
		entityManager.clear();

		assertThat(reviews.findByConcertRecordIdAndConcertRecordUserId(id, owner.getId())).isPresent();
		assertThat(reviews.findByConcertRecordIdAndConcertRecordUserId(id, other.getId())).isEmpty();
		assertThat(tracks.findByConcertRecordIdAndConcertRecordUserIdOrderByTrackOrderAsc(id, owner.getId()))
				.extracting(ConcertSetlistTrackEntity::getTrackOrder).containsExactly(1, 2);
		assertThat(tracks.findByConcertRecordIdAndConcertRecordUserIdOrderByTrackOrderAsc(id, owner.getId()))
				.extracting(ConcertSetlistTrackEntity::getArtistName).containsExactly(artistName, artistName);
		assertThat(tracks.findByConcertRecordIdAndConcertRecordUserIdOrderByTrackOrderAsc(id, other.getId()))
				.isEmpty();

		tracks.deleteByConcertRecordId(id);
		reviews.deleteByConcertRecordId(id);
		records.delete(records.findById(id).orElseThrow());
		entityManager.flush();
		assertThat(reviews.count()).isZero();
		assertThat(tracks.count()).isZero();
	}
}
