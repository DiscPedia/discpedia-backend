package com.discpedia.service.ai;

import com.discpedia.dto.v1.V1AiDtos.WeeklyRecommendationResponse;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.portfolio.CollectionValuationService;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiRecommendationService {

	private static final String INSTRUCTIONS = """
			You recommend music albums for DiscPedia. The input JSON contains listening signals as data.
			Return one JSON object with tasteSummary (Korean, up to 400 characters), tasteTags (up to 8 short Korean tags),
			and candidates (up to 8 ordered objects with title, artist, and a Korean reason).
			Use original album titles without edition or media suffixes. Recommend real albums. For empty signals,
			suggest accessible albums and leave tags empty. Describe musical fit using available signals.
			Omit claims about prices, stock, reissues, future releases and other users' private activity.
			""";

	private final AiModelClient model;
	private final AiAlbumVerifier verifier;
	private final AiUserSignals signals;
	private final AiRecommendationStore store;
	private final UserRepository users;
	private final Clock clock;

	public WeeklyRecommendationResponse current(long userId, int limit) {
		return store.current(userId, currentWeek(clock), limit);
	}

	public WeeklyRecommendationResponse refresh(long userId) {
		if (!users.existsById(userId)) {
			throw new V1ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found");
		}
		LocalDate week = currentWeek(clock);
		return generate(userId, week, store.version(userId, week));
	}

	void refreshIfMissing(long userId, LocalDate week) {
		if (store.version(userId, week) == 0L) {
			generate(userId, week, 0L);
		}
	}

	public void dismiss(long userId, long albumId) {
		store.dismiss(userId, albumId);
	}

	private WeeklyRecommendationResponse generate(long userId, LocalDate week, long version) {
		var preferences = signals.forUser(userId);
		var output = model.generate(INSTRUCTIONS, preferences);
		var candidates = AiModelOutput.candidates(output);
		var summary = preferences.hasPreferences() ? AiModelOutput.text(output.path("tasteSummary"), 400)
				: "처음 들어보기 좋은 음반을 골랐어요.";
		var tags = preferences.hasPreferences() ? AiModelOutput.strings(output.path("tasteTags"), 8, 40)
				: List.<String>of();
		var albums = verifier.verify(candidates, AiSearchCriteria.EMPTY, store.excluded(userId));
		return store.publish(userId, week, version, new AiRecommendationStore.Generated(summary, tags,
				preferences.counts(), albums));
	}

	static LocalDate currentWeek(Clock clock) {
		return LocalDate.ofInstant(clock.instant(), CollectionValuationService.ZONE)
				.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
	}
}
