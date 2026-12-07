package com.discpedia.service.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.discpedia.dto.aladin.AladinMusicReleaseItem;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import com.discpedia.dto.aladin.AladinUsedMusicItem;
import com.discpedia.dto.aladin.AladinUsedMusicResponse;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.ReviewReportEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.repository.ReviewRepository;
import java.time.Clock;
import com.discpedia.service.aladin.AladinAlbumClient;
import com.discpedia.service.aladin.AladinUsedMusicClient;
import com.discpedia.service.catalog.LegacyAladinCatalogClient;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class V1AlbumServiceTests {

	@Mock
	private AladinAlbumClient aladinAlbumClient;

	@Mock
	private AladinUsedMusicClient aladinUsedMusicClient;

	@Mock
	private ReviewRepository reviewRepository;

	@Mock
	private MarketPriceSnapshotRepository snapshots;

	@Test
	void albumDetailCombinesAladinDetailUsedInfoAndReviewSummary() throws Exception {
		V1AlbumService service = new V1AlbumService(new LegacyAladinCatalogClient(aladinAlbumClient, null),
				aladinUsedMusicClient, reviewRepository, snapshots, Clock.systemUTC());
		when(aladinAlbumClient.fetchAlbumDetail(111222333L))
				.thenReturn(new AladinMusicReleaseResponse(List.of(albumItem(111222333L))));
		when(aladinUsedMusicClient.fetchUsedMusicDetail(111222333L))
				.thenReturn(new AladinUsedMusicResponse(1, 1, 1, List.of(usedItem(111222333L))));
		when(reviewRepository.findVisibleByAladinItemId(111222333L, 1L, ReviewReportEntity.HIDE_THRESHOLD)).thenReturn(List.of());

		var response = service.album(1L, 111222333L);

		assertThat(response.aladinItemId()).isEqualTo(111222333L);
		assertThat(response.title()).isEqualTo("Team Baby LP");
		assertThat(response.artistName()).isEqualTo("검정치마");
		assertThat(response.mediaType()).isEqualTo(MediaType.LP);
		assertThat(response.mileage()).isZero();
		assertThat(response.adult()).isFalse();
		assertThat(response.fixedPrice()).isTrue();
		assertThat(response.used().usedPrice()).isEqualTo(39000);
		assertThat(response.used().originalPrice()).isEqualTo(55000);
		assertThat(response.used().usedType()).isEqualTo("userUsed");
		assertThat(response.used().subInfo().get("usedList").get("userUsed").get("minPrice").asInt()).isEqualTo(39000);
		assertThat(response.reviewSummary().ratingCount()).isZero();
	}

	@Test
	void albumDetailIncludesEmptyUsedInfoWhenUsedLookupHasNoItem() {
		V1AlbumService service = new V1AlbumService(new LegacyAladinCatalogClient(aladinAlbumClient, null),
				aladinUsedMusicClient, reviewRepository, snapshots, Clock.systemUTC());
		when(aladinAlbumClient.fetchAlbumDetail(111222333L))
				.thenReturn(new AladinMusicReleaseResponse(List.of(albumItem(111222333L))));
		when(aladinUsedMusicClient.fetchUsedMusicDetail(111222333L))
				.thenReturn(new AladinUsedMusicResponse(0, 0, 0, List.of()));
		when(reviewRepository.findVisibleByAladinItemId(111222333L, 1L, ReviewReportEntity.HIDE_THRESHOLD)).thenReturn(List.of());

		var response = service.album(1L, 111222333L);

		assertThat(response.used().usedPrice()).isZero();
		assertThat(response.used().originalPrice()).isZero();
		assertThat(response.used().usedType()).isNull();
		assertThat(response.used().subInfo()).isNull();
	}

	@Test
	void throwsNotFoundWhenAlbumLookupHasNoItem() {
		V1AlbumService service = new V1AlbumService(new LegacyAladinCatalogClient(aladinAlbumClient, null),
				aladinUsedMusicClient, reviewRepository, snapshots, Clock.systemUTC());
		when(aladinAlbumClient.fetchAlbumDetail(111222333L))
				.thenReturn(new AladinMusicReleaseResponse(List.of()));

		assertThatThrownBy(() -> service.album(1L, 111222333L))
				.isInstanceOfSatisfying(V1ApiException.class, ex -> {
					assertThat(ex.getErrorCode()).isEqualTo("ALBUM_NOT_FOUND");
					assertThat(ex.getMessage()).isEqualTo("Album not found");
				});
	}

	private static AladinMusicReleaseItem albumItem(Long itemId) {
		return new AladinMusicReleaseItem(
				"Team Baby LP",
				"https://example.com/product",
				"검정치마",
				"2026-05-13",
				"상품 설명",
				"U123",
				"9790000000001",
				itemId,
				39000,
				55000,
				"MUSIC",
				"",
				0,
				"https://example.com/cover.jpg",
				1,
				"음반>가요>LP",
				"알라딘(디폴트)",
				31,
				false,
				true,
				0,
				null,
				null,
				null);
	}

	private static AladinUsedMusicItem usedItem(Long itemId) throws Exception {
		return new AladinUsedMusicItem(
				"[중고] Team Baby LP",
				"https://example.com/used",
				"검정치마",
				"2026-05-13",
				"중고 설명",
				"U123",
				"",
				itemId,
				39000,
				55000,
				"USED",
				"",
				0,
				"https://example.com/used.jpg",
				1,
				"중고샵>음반>LP>가요",
				"알라딘(디폴트)",
				31,
				false,
				0,
				new ObjectMapper().readTree("""
						{
						  "usedType": "userUsed",
						  "usedList": {
						    "userUsed": {
						      "minPrice": 39000
						    }
						  }
						}
						"""));
	}
}
