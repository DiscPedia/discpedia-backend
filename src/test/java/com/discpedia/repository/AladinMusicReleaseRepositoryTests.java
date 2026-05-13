package com.discpedia.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.discpedia.dto.aladin.AladinMusicReleaseItem;
import com.discpedia.entity.AladinMusicReleaseEntity;
import com.discpedia.entity.AladinMusicReleaseType;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;

@DataJpaTest(properties = {
		"spring.jpa.hibernate.ddl-auto=validate",
		"spring.flyway.enabled=true"
})
class AladinMusicReleaseRepositoryTests {

	@Autowired
	private AladinMusicReleaseRepository repository;

	@Test
	void findsLatestMarkedItem() {
		repository.save(item("Older", "isbn-1", 1L).toEntity(null, false));
		AladinMusicReleaseEntity latest =
				repository.save(item("Latest", "isbn-2", 2L).toEntity(null, true));

		assertThat(repository.findFirstByLatestItemTrue()).contains(latest);
	}

	@Test
	void clearsLatestMarkedItem() {
		repository.save(item("Latest", "isbn-1", 1L).toEntity(null, true));

		repository.clearLatestItem();

		assertThat(repository.findFirstByLatestItemTrue()).isEmpty();
	}

	@Test
	void findsNewReleasesByCreatedAtDescThenIdDesc() {
		AladinMusicReleaseEntity older = repository.save(entity(
				"Older",
				"isbn-older",
				1L,
				Instant.parse("2026-05-12T00:00:00Z")));
		AladinMusicReleaseEntity sameTimeFirst = repository.save(entity(
				"Same Time First",
				"isbn-same-first",
				2L,
				Instant.parse("2026-05-13T00:00:00Z")));
		AladinMusicReleaseEntity sameTimeSecond = repository.save(entity(
				"Same Time Second",
				"isbn-same-second",
				3L,
				Instant.parse("2026-05-13T00:00:00Z")));

		var page = repository.findAllByOrderByCreatedAtDescIdDesc(PageRequest.of(0, 10));

		assertThat(page.getContent()).containsExactly(sameTimeSecond, sameTimeFirst, older);
	}

	private static AladinMusicReleaseItem item(String title, String isbn13, Long itemId) {
		return new AladinMusicReleaseItem(
				title,
				"https://example.com/" + title,
				"Artist",
				"2026-04-28",
				"Description",
				null,
				isbn13,
				itemId,
				10000,
				12000,
				"MUSIC",
				null,
				100,
				"https://example.com/cover.jpg",
				1,
				"Music",
				"Publisher",
				10,
				false,
				true,
				0,
				null,
				null,
				null);
	}

	private static AladinMusicReleaseEntity entity(String title, String isbn13, Long itemId, Instant createdAt) {
		return AladinMusicReleaseEntity.builder()
				.title(title)
				.type(AladinMusicReleaseType.CD)
				.link("https://example.com/" + title)
				.author("Artist")
				.pubDate("2026-05-13")
				.description("Description")
				.isbn13(isbn13)
				.itemId(itemId)
				.priceSales(10000)
				.priceStandard(12000)
				.cover("https://example.com/cover.jpg")
				.categoryName("Music")
				.publisher("Publisher")
				.latestItem(false)
				.createdAt(createdAt)
				.build();
	}
}
