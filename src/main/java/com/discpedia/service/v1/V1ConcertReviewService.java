package com.discpedia.service.v1;

import com.discpedia.dto.v1.V1ConcertRecordDtos.ConcertReviewResponse;
import com.discpedia.dto.v1.V1ConcertRecordDtos.SaveConcertReviewRequest;
import com.discpedia.entity.ConcertRecordEntity;
import com.discpedia.entity.ConcertReviewEntity;
import com.discpedia.repository.ConcertReviewRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class V1ConcertReviewService {

	private final V1ConcertRecordService recordService;
	private final ConcertReviewRepository reviews;
	private final Clock clock;

	@Transactional
	public ConcertReviewResponse save(long userId, long recordId, SaveConcertReviewRequest request) {
		ConcertRecordEntity record = recordService.requireAttendedRecord(userId, recordId);
		Instant now = clock.instant();
		int rating = request.rating();
		ConcertReviewEntity review = reviews.findByConcertRecordIdAndConcertRecordUserId(recordId, userId).orElse(null);
		if (review == null) {
			review = ConcertReviewEntity.create(record, rating, request.content(), now);
		}
		else {
			review.update(rating, request.content(), now);
		}
		reviews.save(review);
		return new ConcertReviewResponse(review.getRating(), review.getContent(), review.getUpdatedAt().atOffset(ZoneOffset.UTC));
	}

	@Transactional
	public void delete(long userId, long recordId) {
		recordService.requireAttendedRecord(userId, recordId);
		reviews.deleteByConcertRecordId(recordId);
	}
}
