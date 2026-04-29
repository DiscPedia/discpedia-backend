package com.discpedia.service.aladin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.discpedia.config.AladinProperties;
import com.discpedia.dto.aladin.AladinMusicReleaseImportResult;
import com.discpedia.dto.aladin.AladinMusicReleaseItem;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import com.discpedia.entity.AladinMusicReleaseEntity;
import com.discpedia.entity.AladinMusicReleaseType;
import com.discpedia.repository.AladinMusicReleaseRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class AladinMusicReleaseImportServiceTests {

	@Mock
	private AladinMusicReleaseRepository repository;

	@Mock
	private AladinMusicReleaseClient client;

	@Test
	void importsAllPagesWhenDatabaseIsEmpty() {
		AladinMusicReleaseImportService service = service(2, 1000);
		when(repository.findFirstByLatestItemTrue()).thenReturn(Optional.empty());
		when(client.fetchMusicNewReleases(1, 2)).thenReturn(response(
				item("Album 1", "isbn-1", 1L),
				item("Album 2", "isbn-2", 2L)));
		when(client.fetchMusicNewReleases(2, 2)).thenReturn(response(
				item("Album 3", "isbn-3", 3L)));
		when(client.fetchMusicNewReleases(3, 2)).thenReturn(response());

		AladinMusicReleaseImportResult result = service.importNewReleases();

		assertThat(result.fetchedCount()).isEqualTo(3);
		assertThat(result.savedCount()).isEqualTo(3);
		assertThat(result.stoppedByExistingItem()).isFalse();
		List<AladinMusicReleaseEntity> saved = savedEntities();
		assertThat(saved).extracting(AladinMusicReleaseEntity::getTitle)
				.containsExactly("Album 1", "Album 2", "Album 3");
		assertThat(saved.get(0).isLatestItem()).isTrue();
		assertThat(saved.get(1).isLatestItem()).isFalse();
	}

	@Test
	void stopsBeforeExistingLatestItemOnFirstPage() {
		AladinMusicReleaseImportService service = service(3, 1000);
		when(repository.findFirstByLatestItemTrue()).thenReturn(Optional.of(entity("Previous", "isbn-2", 2L, true)));
		when(client.fetchMusicNewReleases(1, 3)).thenReturn(response(
				item("Album 1", "isbn-1", 1L),
				item("Previous", "isbn-2", 2L),
				item("Older", "isbn-3", 3L)));

		AladinMusicReleaseImportResult result = service.importNewReleases();

		assertThat(result.fetchedCount()).isEqualTo(1);
		assertThat(result.savedCount()).isEqualTo(1);
		assertThat(result.stoppedByExistingItem()).isTrue();
		assertThat(savedEntities()).extracting(AladinMusicReleaseEntity::getTitle)
				.containsExactly("Album 1");
	}

	@Test
	void stopsBeforeExistingLatestItemOnSecondPage() {
		AladinMusicReleaseImportService service = service(2, 1000);
		when(repository.findFirstByLatestItemTrue()).thenReturn(Optional.of(entity("Previous", null, 4L, true)));
		when(client.fetchMusicNewReleases(1, 2)).thenReturn(response(
				item("Album 1", "isbn-1", 1L),
				item("Album 2", "isbn-2", 2L)));
		when(client.fetchMusicNewReleases(2, 2)).thenReturn(response(
				item("Album 3", null, 3L),
				item("Previous", null, 4L)));

		AladinMusicReleaseImportResult result = service.importNewReleases();

		assertThat(result.fetchedCount()).isEqualTo(3);
		assertThat(result.savedCount()).isEqualTo(3);
		assertThat(result.stoppedByExistingItem()).isTrue();
		assertThat(savedEntities()).extracting(AladinMusicReleaseEntity::getTitle)
				.containsExactly("Album 1", "Album 2", "Album 3");
	}

	@Test
	void savesDuplicateItemsFromOneRunOnlyOnce() {
		AladinMusicReleaseImportService service = service(3, 1000);
		when(repository.findFirstByLatestItemTrue()).thenReturn(Optional.empty());
		when(client.fetchMusicNewReleases(1, 3)).thenReturn(response(
				item("Album 1", "isbn-1", 1L),
				item("Album 1 duplicate", "isbn-1", 1L),
				item("Album 2", "isbn-2", 2L)));
		when(client.fetchMusicNewReleases(2, 3)).thenReturn(response());

		AladinMusicReleaseImportResult result = service.importNewReleases();

		assertThat(result.fetchedCount()).isEqualTo(2);
		assertThat(savedEntities()).extracting(AladinMusicReleaseEntity::getTitle)
				.containsExactly("Album 1", "Album 2");
	}

	@Test
	void fallsBackToItemIdWhenIsbn13IsMissing() {
		AladinMusicReleaseImportService service = service(2, 1000);
		when(repository.findFirstByLatestItemTrue()).thenReturn(Optional.of(entity("Previous", null, 20L, true)));
		when(client.fetchMusicNewReleases(1, 2)).thenReturn(response(
				item("Album 1", null, 10L),
				item("Previous", null, 20L)));

		AladinMusicReleaseImportResult result = service.importNewReleases();

		assertThat(result.fetchedCount()).isEqualTo(1);
		assertThat(result.stoppedByExistingItem()).isTrue();
		assertThat(savedEntities()).extracting(AladinMusicReleaseEntity::getItemId)
				.containsExactly(10L);
	}

	@Test
	void savesBlankIsbn13AsNull() {
		AladinMusicReleaseImportService service = service(2, 1000);
		when(repository.findFirstByLatestItemTrue()).thenReturn(Optional.empty());
		when(client.fetchMusicNewReleases(1, 2)).thenReturn(response(
				item("Album 1", "", 10L),
				item("Album 2", "   ", 20L)));
		when(client.fetchMusicNewReleases(2, 2)).thenReturn(response());

		AladinMusicReleaseImportResult result = service.importNewReleases();

		assertThat(result.fetchedCount()).isEqualTo(2);
		assertThat(savedEntities()).extracting(AladinMusicReleaseEntity::getIsbn13)
				.containsExactly(null, null);
	}

	@Test
	void classifiesReleaseTypeFromTitleWhenSaving() {
		AladinMusicReleaseImportService service = service(4, 1000);
		when(repository.findFirstByLatestItemTrue()).thenReturn(Optional.empty());
		when(client.fetchMusicNewReleases(1, 4)).thenReturn(response(
				item("Some Album LP", "isbn-1", 1L),
				item("Some Album", "isbn-2", 2L),
				item(null, "isbn-3", 3L),
				item("", "isbn-4", 4L)));
		when(client.fetchMusicNewReleases(2, 4)).thenReturn(response());

		service.importNewReleases();

		assertThat(savedEntities()).extracting(AladinMusicReleaseEntity::getType)
				.containsExactly(
						AladinMusicReleaseType.LP,
						AladinMusicReleaseType.CD,
						AladinMusicReleaseType.CD,
						AladinMusicReleaseType.CD);
	}

	@Test
	void doesNotSaveWhenNoNewItemsAreFound() {
		AladinMusicReleaseImportService service = service(2, 1000);
		when(repository.findFirstByLatestItemTrue()).thenReturn(Optional.of(entity("Previous", "isbn-1", 1L, true)));
		when(client.fetchMusicNewReleases(1, 2)).thenReturn(response(item("Previous", "isbn-1", 1L)));

		AladinMusicReleaseImportResult result = service.importNewReleases();

		assertThat(result.savedCount()).isZero();
		verify(repository, never()).clearLatestItem();
		verify(repository, never()).saveAll(org.mockito.ArgumentMatchers.any());
	}

	@Test
	void readsSubInfoObjectFromAladinResponse() throws JacksonException {
		String json = """
				{
					"item": [
						{
							"title": "Album 1",
							"isbn13": "isbn-1",
							"itemId": 1,
							"subInfo": {
								"itemPage": 12,
								"barcode": "8800000000000"
							}
						}
					]
				}
				""";

		AladinMusicReleaseResponse response = new ObjectMapper().readValue(json, AladinMusicReleaseResponse.class);

		assertThat(response.items()).hasSize(1);
		assertThat(response.items().get(0).subInfo().get("barcode").asText()).isEqualTo("8800000000000");
	}

	private AladinMusicReleaseImportService service(int maxResults, int maxItems) {
		AladinProperties properties = new AladinProperties();
		properties.getMusicNewReleases().setMaxResults(maxResults);
		properties.getMusicNewReleases().setMaxItems(maxItems);
		return new AladinMusicReleaseImportService(repository, client, properties, new ObjectMapper());
	}

	@SuppressWarnings("unchecked")
	private List<AladinMusicReleaseEntity> savedEntities() {
		ArgumentCaptor<Iterable<AladinMusicReleaseEntity>> captor = ArgumentCaptor.forClass(Iterable.class);
		verify(repository).saveAll(captor.capture());
		List<AladinMusicReleaseEntity> saved = new ArrayList<>();
		captor.getValue().forEach(saved::add);
		return saved;
	}

	private static AladinMusicReleaseResponse response(AladinMusicReleaseItem... items) {
		return new AladinMusicReleaseResponse(List.of(items));
	}

	private static AladinMusicReleaseEntity entity(String title, String isbn13, Long itemId, boolean latestItem) {
		return item(title, isbn13, itemId).toEntity(null, latestItem);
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
