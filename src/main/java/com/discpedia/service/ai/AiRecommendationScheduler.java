package com.discpedia.service.ai;

import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.AiRecommendationSetRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.ai.weekly-scheduling-enabled", havingValue = "true")
class AiRecommendationScheduler {

	private final AiRecommendationSetRepository sets;
	private final AiRecommendationService recommendations;
	private final Clock clock;

	@Scheduled(cron = "${app.ai.weekly-cron:0 0 6 * * MON}", zone = "Asia/Seoul")
	void refresh() {
		LocalDate week = AiRecommendationService.currentWeek(clock);
		long afterUserId = 0L;
		List<Long> batch;
		do {
			batch = sets.findUserIdsForWeek(week.minusWeeks(1), afterUserId, PageRequest.of(0, 50));
			for (long userId : batch) {
				try {
					recommendations.refreshIfMissing(userId, week);
				}
				catch (V1ApiException ex) {
					log.warn("ai_weekly_refresh_failed userId={} code={}", userId, ex.getErrorCode());
					if ("AI_MODEL_NOT_CONFIGURED".equals(ex.getErrorCode())) {
						return;
					}
				}
				afterUserId = userId;
			}
		}
		while (!batch.isEmpty());
	}
}
