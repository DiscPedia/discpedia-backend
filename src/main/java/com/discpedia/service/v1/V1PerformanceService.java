package com.discpedia.service.v1;

import com.discpedia.dto.v1.V1PerformanceDtos.PerformanceDetailResponse;
import com.discpedia.dto.v1.V1PerformanceDtos.PerformanceListResponse;
import com.discpedia.dto.v1.V1PerformanceDtos.PerformanceResponse;
import com.discpedia.service.kopis.KopisClient;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class V1PerformanceService {

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	private final KopisClient kopis;
	private final Clock clock;

	public PerformanceDetailResponse detail(String kopisId) {
		if (!kopisId.matches("PF[0-9]+")) {
			throw new IllegalArgumentException("Invalid KOPIS performance ID");
		}
		var detail = kopis.detail(kopisId);
		var performance = detail.performance();
		return new PerformanceDetailResponse(performance.kopisId(), performance.concertName(),
				performance.startDate(), performance.endDate(), performance.venue(), performance.posterImageUrl(),
				detail.cast(), detail.schedule());
	}

	public PerformanceListResponse list(String keyword, LocalDate startDate, LocalDate endDate, int page, int size) {
		LocalDate start = startDate == null ? LocalDate.ofInstant(clock.instant(), SEOUL) : startDate;
		if (start.getYear() < 1 || start.getYear() > 9999) {
			throw new IllegalArgumentException("Performance dates must use a four-digit year");
		}
		LocalDate end = endDate == null ? start.plusDays(30) : endDate;
		String query = keyword == null ? "" : keyword.strip();
		long days = ChronoUnit.DAYS.between(start, end);
		if (end.getYear() < 1 || end.getYear() > 9999 || days < 0 || days > 30 || page < 0 || page > 998 || size < 1 || size > 50
				|| query.codePointCount(0, query.length()) > 100) {
			throw new IllegalArgumentException("Invalid performance search parameters");
		}
		var performances = kopis.search(query, start, end, page + 1, size);
		boolean hasNext = performances.size() == size && page < 998
				&& !kopis.search(query, start, end, page + 2, size).isEmpty();
		var items = performances.stream().map(item -> new PerformanceResponse(item.kopisId(), item.concertName(),
				item.startDate(), item.endDate(), item.venue(), item.posterImageUrl())).toList();
		return new PerformanceListResponse(items, page, size, hasNext);
	}
}
