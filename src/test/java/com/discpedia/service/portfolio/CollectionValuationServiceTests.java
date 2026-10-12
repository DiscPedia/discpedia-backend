package com.discpedia.service.portfolio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.CollectionItemEntity;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CollectionValuationServiceTests {

	@Mock
	private MarketPriceSnapshotRepository repository;

	private final Clock clock = Clock.fixed(Instant.parse("2026-10-11T15:30:00Z"), ZoneOffset.UTC);

	@Test
	void valuesBelowPurchasePriceUsingLatestValidSnapshotAndKoreanDate() {
		CollectionItemEntity item = item(1L, 50000);
		LocalDate date = LocalDate.of(2026, 10, 12);
		when(repository.findLatestValidPrices(List.of(1L), date)).thenReturn(List.of(
				MarketPriceSnapshotEntity.create(1L, date, 30000, 2, clock.instant())));
		CollectionValuationService service = new CollectionValuationService(repository, clock);

		var prices = service.prices(List.of(item));

		assertThat(service.price(item, prices)).isEqualTo(30000);
		assertThat(service.usesFallback(item, prices)).isFalse();
	}

	@Test
	void keepsExistingEstimateWhenNoValidMarketPriceExists() {
		CollectionItemEntity item = item(1L, 50000);
		when(repository.findLatestValidPrices(List.of(1L), LocalDate.of(2026, 10, 12))).thenReturn(List.of());
		CollectionValuationService service = new CollectionValuationService(repository, clock);

		var prices = service.prices(List.of(item));

		assertThat(service.price(item, prices)).isEqualTo(50000);
		assertThat(service.usesFallback(item, prices)).isTrue();
		assertThat(service.prices(List.of())).isEmpty();
	}

	private static CollectionItemEntity item(Long albumId, int purchasePrice) {
		return CollectionItemEntity.create(UserEntity.oauth("kakao", "unit", null, "unit", null),
				albumId, "Album", "Artist", null, MediaType.LP, "음반>록", null, 40000, 35000,
				CollectionStatus.OWNED, AlbumCondition.USED, purchasePrice, null, null, null);
	}
}
