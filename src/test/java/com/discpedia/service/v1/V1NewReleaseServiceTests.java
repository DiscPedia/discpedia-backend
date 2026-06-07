package com.discpedia.service.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.entity.AladinMusicReleaseEntity;
import com.discpedia.entity.AladinMusicReleaseType;
import com.discpedia.repository.AladinMusicReleaseRepository;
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
	void filtersStoredReleasesByMediaTypeAndGenreCategoryIds() {
		AladinMusicReleaseEntity release = AladinMusicReleaseEntity.builder()
				.id(1L)
				.title("Indie Rock LP")
				.type(AladinMusicReleaseType.LP)
				.author("Artist")
				.itemId(111222333L)
				.categoryId(6752)
				.categoryName("음반>가요>록/모던록/얼터너티브")
				.latestItem(true)
				.createdAt(Instant.parse("2026-05-13T00:00:00Z"))
				.build();
		when(repository.findAllByTypeAndCategoryIdInOrderByCreatedAtDescIdDesc(
						AladinMusicReleaseType.LP,
						MusicGenre.INDIE_ROCK.categoryIds(),
						PageRequest.of(0, 20)))
				.thenReturn(new PageImpl<>(List.of(release), PageRequest.of(0, 20), 1));

		var response = service.newReleases(MediaType.LP, MusicGenre.INDIE_ROCK, 0, 20);

		assertThat(response.items()).singleElement().satisfies(item -> {
			assertThat(item.mediaType()).isEqualTo(MediaType.LP);
			assertThat(item.categoryName()).isEqualTo("음반>가요>록/모던록/얼터너티브");
		});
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
}
