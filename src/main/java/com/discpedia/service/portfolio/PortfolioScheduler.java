package com.discpedia.service.portfolio;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.portfolio.scheduling-enabled", havingValue = "true", matchIfMissing = true)
public class PortfolioScheduler {

	private static final Logger log = LoggerFactory.getLogger(PortfolioScheduler.class);

	private final MarketPriceCollectionService service;

	@Scheduled(cron = "${app.portfolio.cron:0 30 23 * * *}", zone = "Asia/Seoul")
	public void collectAndRecord() {
		var result = service.collectDailyPrices();
		log.info("portfolio_daily_collection_completed savedCount={} skippedCount={} failedCount={} recordedUserCount={} failedUserCount={}",
				result.savedCount(), result.skippedCount(), result.failedCount(), result.recordedUserCount(), result.failedUserCount());
	}
}
