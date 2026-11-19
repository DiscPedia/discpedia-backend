package com.discpedia.service.aladin;

import com.discpedia.config.AladinProperties;
import com.discpedia.dto.aladin.AladinMusicReleaseImportResult;
import com.discpedia.dto.aladin.AladinMusicReleaseItem;
import com.discpedia.dto.aladin.AladinMusicReleaseResponse;
import com.discpedia.entity.AladinMusicReleaseEntity;
import com.discpedia.repository.AladinMusicReleaseRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@RequiredArgsConstructor
@Service
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "aladin")
public class AladinMusicReleaseImportService {

	private final AladinMusicReleaseRepository repository;
	private final AladinMusicReleaseClient client;
	private final AladinProperties properties;
	private final ObjectMapper objectMapper;

	@Transactional
	public AladinMusicReleaseImportResult importNewReleases() {
		String latestIdentity = repository.findFirstByLatestItemTrue()
				.map(AladinMusicReleaseEntity::identityValue)
				.orElse(null);
		List<AladinMusicReleaseItem> fetchedItems = new ArrayList<>();
		Set<String> seenIdentities = new HashSet<>();
		boolean stoppedByExistingItem = false;
		int maxResults = properties.getMusicNewReleases().getMaxResults();
		int maxItems = properties.getMusicNewReleases().getMaxItems();
		int maxPages = (int) Math.ceil((double) maxItems / maxResults);

		for (int start = 1; start <= maxPages; start++) {
			AladinMusicReleaseResponse response = client.fetchMusicNewReleases(start, maxResults);
			List<AladinMusicReleaseItem> pageItems = response == null ? List.of() : response.items();
			if (pageItems.isEmpty()) {
				break;
			}
			for (AladinMusicReleaseItem item : pageItems) {
				String identity = item.identityValue();
				if (identity == null) {
					continue;
				}
				if (identity.equals(latestIdentity)) {
					stoppedByExistingItem = true;
					break;
				}
				if (seenIdentities.add(identity) && !exists(item)) {
					fetchedItems.add(item);
				}
				if (fetchedItems.size() >= maxItems) {
					break;
				}
			}
			if (stoppedByExistingItem || fetchedItems.size() >= maxItems) {
				break;
			}
		}

		if (fetchedItems.isEmpty()) {
			return new AladinMusicReleaseImportResult(0, 0, stoppedByExistingItem);
		}

		repository.clearLatestItem();
		List<AladinMusicReleaseEntity> releases = new ArrayList<>(fetchedItems.size());
		for (int i = 0; i < fetchedItems.size(); i++) {
			AladinMusicReleaseItem item = fetchedItems.get(i);
			releases.add(item.toEntity(subInfo(item), i == 0));
		}
		repository.saveAll(releases);
		return new AladinMusicReleaseImportResult(fetchedItems.size(), fetchedItems.size(), stoppedByExistingItem);
	}

	private boolean exists(AladinMusicReleaseItem item) {
		if (item.isbn13() != null && !item.isbn13().isBlank() && repository.existsByIsbn13(item.isbn13())) {
			return true;
		}
		return item.itemId() != null && repository.existsByItemId(item.itemId());
	}

	private String subInfo(AladinMusicReleaseItem item) {
		if (item.subInfo() == null || item.subInfo().isNull()) {
			return null;
		}
		try {
			return objectMapper.writeValueAsString(item.subInfo());
		}
		catch (JacksonException ex) {
			throw new IllegalArgumentException("Failed to serialize Aladin subInfo", ex);
		}
	}
}
