package com.discpedia.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.discpedia.entity.AladinMusicReleaseEntity;
import com.discpedia.service.AladinMusicReleaseItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest(properties = {
		"spring.jpa.hibernate.ddl-auto=validate",
		"spring.flyway.enabled=true"
})
class AladinMusicReleaseRepositoryTests {

	@Autowired
	private AladinMusicReleaseRepository repository;

	@Test
	void findsLatestMarkedItem() {
		repository.save(AladinMusicReleaseEntity.from(item("Older", "isbn-1", 1L), null, false));
		AladinMusicReleaseEntity latest =
				repository.save(AladinMusicReleaseEntity.from(item("Latest", "isbn-2", 2L), null, true));

		assertThat(repository.findFirstByLatestItemTrue()).contains(latest);
	}

	@Test
	void clearsLatestMarkedItem() {
		repository.save(AladinMusicReleaseEntity.from(item("Latest", "isbn-1", 1L), null, true));

		repository.clearLatestItem();

		assertThat(repository.findFirstByLatestItemTrue()).isEmpty();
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
}
