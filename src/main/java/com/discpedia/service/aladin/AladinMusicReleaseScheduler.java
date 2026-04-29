package com.discpedia.service.aladin;

import com.discpedia.dto.aladin.AladinMusicReleaseImportResult;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class AladinMusicReleaseScheduler {

	private static final Logger log = LoggerFactory.getLogger(AladinMusicReleaseScheduler.class);

	private final AladinMusicReleaseImportService importService;

	@Scheduled(cron = "${aladin.music-new-releases.cron:0 0 3 * * *}", zone = "Asia/Seoul")
	public void importNewReleases() {
		AladinMusicReleaseImportResult result = importService.importNewReleases();
		log.info(
				"aladin_music_new_releases_imported fetchedCount={} savedCount={} stoppedByExistingItem={}",
				result.fetchedCount(),
				result.savedCount(),
				result.stoppedByExistingItem());
	}
}
