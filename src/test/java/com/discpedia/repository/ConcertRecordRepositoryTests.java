package com.discpedia.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.discpedia.dto.v1.P2ApiEnums.AttendanceStatus;
import com.discpedia.entity.ArtistEntity;
import com.discpedia.entity.ConcertRecordEntity;
import com.discpedia.entity.UserEntity;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;

@DataJpaTest
class ConcertRecordRepositoryTests {

	private static final LocalDate DATE = LocalDate.of(2026, 9, 12);
	private static final Instant NOW = Instant.parse("2026-09-12T12:00:00Z");

	@Autowired
	private ConcertRecordRepository records;

	@Autowired
	private UserRepository users;

	@Autowired
	private ArtistRepository artists;

	@Test
	void savesArtistSnapshotAndLimitsQueriesToOwner() {
		UserEntity owner = user("concert-owner");
		UserEntity other = user("concert-other");
		ArtistEntity artist = artists.save(ArtistEntity.create("hanroro", "한로로", "ㅎ"));
		ConcertRecordEntity record = records.saveAndFlush(ConcertRecordEntity.create(owner, artist, null,
				"단독 공연", DATE, LocalTime.of(19, 0), "2회차", AttendanceStatus.ATTENDED,
				"올림픽홀", null, null, NOW));

		assertThat(record.getArtistName()).isEqualTo("한로로");
		assertThat(record.getSessionKey()).isEqualTo("T:19:00");
		assertThat(records.findByIdAndUserId(record.getId(), owner.getId())).isPresent();
		assertThat(records.findByIdAndUserId(record.getId(), other.getId())).isEmpty();
		assertThat(records.findByUserIdOrderByConcertDateDescIdDesc(owner.getId(), PageRequest.of(0, 20)))
				.hasSize(1);
	}

	@Test
	void rejectsDuplicatePerformanceAfterNormalizingNameVenueAndSession() {
		UserEntity owner = user("concert-duplicate");
		records.saveAndFlush(manual(owner, "  Indie  Live ", " Olympic  Hall ", " 1회차 "));
		ConcertRecordEntity duplicate = manual(owner, "indie live", "olympic hall", "1회차");
		duplicate.changeArtist(null, "다른 아티스트", NOW);

		assertThat(duplicate.getConcertNameKey()).isEqualTo("indie live");
		assertThat(duplicate.getVenueKey()).isEqualTo("olympic hall");
		assertThat(records.existsByUserIdAndConcertNameKeyAndConcertDateAndVenueKeyAndSessionKey(
				owner.getId(), duplicate.getConcertNameKey(), DATE, duplicate.getVenueKey(),
				duplicate.getSessionKey())).isTrue();
		assertThatThrownBy(() -> records.saveAndFlush(duplicate))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void allowsDifferentSessionsOnTheSameDate() {
		UserEntity owner = user("concert-sessions");
		records.saveAndFlush(manual(owner, "Indie Live", "Olympic Hall", "1회차"));
		ConcertRecordEntity second = records.saveAndFlush(manual(owner, "Indie Live", "Olympic Hall", "2회차"));

		assertThat(records.existsByUserIdAndConcertNameKeyAndConcertDateAndVenueKeyAndSessionKeyAndIdNot(
				owner.getId(), second.getConcertNameKey(), DATE, second.getVenueKey(), second.getSessionKey(),
				second.getId())).isFalse();
	}

	private UserEntity user(String providerId) {
		return users.save(UserEntity.oauth("kakao", providerId, null, "test", null));
	}

	private ConcertRecordEntity manual(UserEntity user, String name, String venue, String sessionLabel) {
		return ConcertRecordEntity.create(user, null, "새 아티스트", name, DATE, null, sessionLabel,
				AttendanceStatus.PLANNED, venue, null, null, NOW);
	}
}
