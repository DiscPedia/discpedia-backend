package com.discpedia.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.entity.PortfolioSnapshotEntity;
import com.discpedia.entity.UserEntity;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class PortfolioRepositoryTests {

	@Autowired
	private MarketPriceSnapshotRepository prices;

	@Autowired
	private PortfolioSnapshotRepository snapshots;

	@Autowired
	private UserRepository users;

	private static final LocalDate DATE = LocalDate.of(2026, 10, 12);
	private static final Instant NOW = Instant.parse("2026-10-12T00:00:00Z");

	@Test
	void findsLatestNonNullPricePerRequestedAlbumWithoutUsingFuturePrices() {
		prices.save(MarketPriceSnapshotEntity.create(1L, DATE.minusDays(2), 50000, 2, NOW));
		prices.save(MarketPriceSnapshotEntity.create(1L, DATE.minusDays(1), 30000, 1, NOW));
		prices.save(MarketPriceSnapshotEntity.create(1L, DATE, null, 0, NOW));
		prices.save(MarketPriceSnapshotEntity.create(1L, DATE.plusDays(1), 70000, 1, NOW));
		prices.save(MarketPriceSnapshotEntity.create(2L, DATE, 20000, 1, NOW));
		prices.save(MarketPriceSnapshotEntity.create(3L, DATE, null, 0, NOW));

		assertThat(prices.findLatestValidPrices(List.of(1L, 3L), DATE))
				.singleElement().satisfies(s -> {
					assertThat(s.getRepresentativePrice()).isEqualTo(30000);
					assertThat(s.getSnapshotDate()).isEqualTo(DATE.minusDays(1));
				});
	}

	@Test
	void rejectsDuplicateAlbumAndDate() {
		prices.saveAndFlush(MarketPriceSnapshotEntity.create(1L, DATE, 30000, 1, NOW));
		assertThatThrownBy(() -> prices.saveAndFlush(MarketPriceSnapshotEntity.create(1L, DATE, 40000, 1, NOW)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void rejectsDuplicateUserAndDate() {
		UserEntity user = users.save(UserEntity.oauth("kakao", "snapshot-unique", null, "test", null));
		snapshots.saveAndFlush(PortfolioSnapshotEntity.create(user, DATE, 30000, 1, 0, NOW));
		assertThatThrownBy(() -> snapshots.saveAndFlush(PortfolioSnapshotEntity.create(user, DATE, 40000, 1, 0, NOW)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}
}
