package com.discpedia.service.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.discpedia.dto.aladin.AladinMusicReleaseItem;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.entity.AladinMusicReleaseEntity;
import com.discpedia.entity.AladinMusicReleaseType;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.AladinMusicReleaseRepository;
import com.discpedia.service.aladin.AladinMusicReleaseClient;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class V1NewReleaseServiceTests {

	@Mock
	private AladinMusicReleaseRepository repository;

	@Mock
	private AladinMusicReleaseClient aladinMusicReleaseClient;

	@Captor
	private ArgumentCaptor<PageRequest> pageRequestCaptor;

	@InjectMocks
	private V1NewReleaseService service;

	@Test
	void clampsPageAndSizeAndReturnsEmptyPage() {
		when(repository.findAllByOrderByCreatedAtDescIdDesc(pageRequestCaptor.capture()))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 50), 0));

		var response = service.newReleases(-1, 100);

		assertThat(pageRequestCaptor.getValue().getPageNumber()).isZero();
		assertThat(pageRequestCaptor.getValue().getPageSize()).isEqualTo(50);
		assertThat(response.items()).isEmpty();
		assertThat(response.totalItems()).isZero();
		assertThat(response.totalPages()).isZero();
		assertThat(response.hasNext()).isFalse();
	}

	@Test
	void mapsStoredAladinReleaseToResponse() {
		AladinMusicReleaseEntity release = AladinMusicReleaseEntity.builder()
				.id(1L)
				.title("Team Baby LP")
				.type(AladinMusicReleaseType.LP)
				.link("https://example.com/new-release")
				.author("검정치마")
				.pubDate("2026-05-13")
				.isbn13("9790000000001")
				.itemId(111222333L)
				.priceSales(39000)
				.priceStandard(55000)
				.cover("https://example.com/new-release.jpg")
				.categoryName("음반>가요>LP")
				.publisher("알라딘(디폴트)")
				.latestItem(true)
				.createdAt(Instant.parse("2026-05-13T00:00:00Z"))
				.build();
		when(repository.findAllByOrderByCreatedAtDescIdDesc(PageRequest.of(0, 20)))
				.thenReturn(new PageImpl<>(List.of(release), PageRequest.of(0, 20), 1));

		var response = service.newReleases(0, 20);

		assertThat(response.items()).singleElement().satisfies(item -> {
			assertThat(item.newReleaseId()).isEqualTo(1L);
			assertThat(item.aladinItemId()).isEqualTo(111222333L);
			assertThat(item.title()).isEqualTo("Team Baby LP");
			assertThat(item.artistName()).isEqualTo("검정치마");
			assertThat(item.mediaType()).isEqualTo(MediaType.LP);
			assertThat(item.releaseDate()).isEqualTo("2026-05-13");
			assertThat(item.priceSales()).isEqualTo(39000);
			assertThat(item.priceStandard()).isEqualTo(55000);
			assertThat(item.coverImageUrl()).isEqualTo("https://example.com/new-release.jpg");
			assertThat(item.productUrl()).isEqualTo("https://example.com/new-release");
			assertThat(item.categoryName()).isEqualTo("음반>가요>LP");
			assertThat(item.publisher()).isEqualTo("알라딘(디폴트)");
		});
	}

	@Test
	void mapsAladinReleaseDetailToResponse() {
		AladinMusicReleaseItem item = new AladinMusicReleaseItem(
				"Team Baby LP",
				"https://example.com/new-release",
				"검정치마",
				"2026-05-13",
				"신보 설명",
				"U123",
				"9790000000001",
				111222333L,
				39000,
				55000,
				"MUSIC",
				"",
				0,
				"https://example.com/new-release.jpg",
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
		when(aladinMusicReleaseClient.fetchMusicReleaseDetail(111222333L))
				.thenReturn(new AladinMusicReleaseResponse(List.of(item)));

		var response = service.newRelease(111222333L);

		assertThat(response.aladinItemId()).isEqualTo(111222333L);
		assertThat(response.title()).isEqualTo("Team Baby LP");
		assertThat(response.artistName()).isEqualTo("검정치마");
		assertThat(response.mediaType()).isEqualTo(MediaType.LP);
		assertThat(response.priceSales()).isEqualTo(39000);
		assertThat(response.priceStandard()).isEqualTo(55000);
		assertThat(response.coverImageUrl()).isEqualTo("https://example.com/new-release.jpg");
		assertThat(response.productUrl()).isEqualTo("https://example.com/new-release");
		assertThat(response.categoryName()).isEqualTo("음반>가요>LP");
		assertThat(response.publisher()).isEqualTo("알라딘(디폴트)");
		assertThat(response.description()).isEqualTo("신보 설명");
		assertThat(response.pubDate()).isEqualTo("2026-05-13");
		assertThat(response.isbn()).isEqualTo("U123");
		assertThat(response.isbn13()).isEqualTo("9790000000001");
		assertThat(response.mallType()).isEqualTo("MUSIC");
		assertThat(response.stockStatus()).isEmpty();
		assertThat(response.mileage()).isZero();
		assertThat(response.salesPoint()).isEqualTo(31);
		assertThat(response.adult()).isFalse();
		assertThat(response.fixedPrice()).isTrue();
		assertThat(response.customerReviewRank()).isZero();
	}

	@Test
	void throwsNotFoundWhenAladinReleaseDetailIsEmpty() {
		when(aladinMusicReleaseClient.fetchMusicReleaseDetail(111222333L))
				.thenReturn(new AladinMusicReleaseResponse(List.of()));

		assertThatThrownBy(() -> service.newRelease(111222333L))
				.isInstanceOfSatisfying(V1ApiException.class, ex -> {
					assertThat(ex.getErrorCode()).isEqualTo("NEW_RELEASE_NOT_FOUND");
					assertThat(ex.getMessage()).isEqualTo("New release not found");
				});
	}

	@Test
	void throwsNotFoundWhenAladinReleaseDetailIsNull() {
		when(aladinMusicReleaseClient.fetchMusicReleaseDetail(111222333L)).thenReturn(null);

		assertThatThrownBy(() -> service.newRelease(111222333L))
				.isInstanceOfSatisfying(V1ApiException.class, ex ->
						assertThat(ex.getErrorCode()).isEqualTo("NEW_RELEASE_NOT_FOUND"));
	}
}
