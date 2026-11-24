package com.discpedia.service.aladin;

import com.discpedia.dto.aladin.AladinMusicReleaseImportResult;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "aladin")
public class AladinMusicReleaseScheduler {

	private static final Logger log = LoggerFactory.getLogger(AladinMusicReleaseScheduler.class);

	private final AladinMusicReleaseImportService importService;

	@Scheduled(cron = "${aladin.music-new-releases.cron:0 0 3 * * *}", zone = "Asia/Seoul")
	public void importNewReleases() {
		long startedAt = System.nanoTime();
		log.info("aladin_music_new_releases_import_started");
		try {
			AladinMusicReleaseImportResult result = importService.importNewReleases();
			log.info(
					"aladin_music_new_releases_imported fetchedCount={} savedCount={} stoppedByExistingItem={} durationMs={}",
					result.fetchedCount(),
					result.savedCount(),
					result.stoppedByExistingItem(),
					durationMs(startedAt));
		}
		catch (RuntimeException ex) {
			log.error("aladin_music_new_releases_import_failed durationMs={}", durationMs(startedAt), ex);
			throw ex;
		}
	}

	private static long durationMs(long startedAt) {
		return (System.nanoTime() - startedAt) / 1_000_000;
	}
}
