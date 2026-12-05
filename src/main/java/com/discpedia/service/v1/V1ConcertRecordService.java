package com.discpedia.service.v1;

import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.P2ApiEnums.AttendanceStatus;
import com.discpedia.dto.v1.V1ConcertRecordDtos.ConcertArtistResponse;
import com.discpedia.dto.v1.V1ConcertRecordDtos.ConcertRecordDetailResponse;
import com.discpedia.dto.v1.V1ConcertRecordDtos.ConcertRecordResponse;
import com.discpedia.dto.v1.V1ConcertRecordDtos.ConcertReviewPreviewResponse;
import com.discpedia.dto.v1.V1ConcertRecordDtos.ConcertReviewResponse;
import com.discpedia.dto.v1.V1ConcertRecordDtos.CreateConcertRecordRequest;
import com.discpedia.dto.v1.V1ConcertRecordDtos.SetlistTrack;
import com.discpedia.entity.ArtistEntity;
import com.discpedia.entity.ConcertRecordEntity;
import com.discpedia.entity.ConcertReviewEntity;
import com.discpedia.entity.ConcertSetlistTrackEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.ArtistRepository;
import com.discpedia.repository.ConcertRecordRepository;
import com.discpedia.repository.ConcertReviewRepository;
import com.discpedia.repository.ConcertSetlistTrackRepository;
import com.discpedia.repository.UserRepository;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class V1ConcertRecordService {

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	private final ConcertRecordRepository records;
	private final ConcertReviewRepository reviews;
	private final ConcertSetlistTrackRepository tracks;
	private final UserRepository users;
	private final ArtistRepository artists;
	private final Clock clock;

	@Transactional
	public ConcertRecordDetailResponse create(long userId, CreateConcertRecordRequest request) {
		AttendanceStatus status = request.attendanceStatus() == null ? AttendanceStatus.PLANNED : request.attendanceStatus();
		validateCreateRequest(request, status);

		var user = users.findLockedById(userId).orElseThrow(() ->
				new V1ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		ArtistEntity artist = request.artistId() == null ? null : artists.findById(request.artistId())
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ARTIST_NOT_FOUND", "Artist not found"));
		var record = ConcertRecordEntity.create(user, artist,
				artist == null ? request.artistName().strip() : null,
				request.concertName(), request.concertDate(),
				request.startTime() == null ? null : LocalTime.parse(request.startTime()),
				blankToNull(request.sessionLabel()), status, request.venue(), request.seat(),
				request.posterImageUrl(), clock.instant());
		if (records.existsByUserIdAndConcertNameKeyAndConcertDateAndVenueKeyAndSessionKey(
				userId, record.getConcertNameKey(), record.getConcertDate(), record.getVenueKey(), record.getSessionKey())) {
			throw new V1ApiException(HttpStatus.CONFLICT, "CONCERT_RECORD_ALREADY_EXISTS", "Concert record already exists");
		}
		records.saveAndFlush(record);
		return toDetail(record, null, List.of());
	}

	@Transactional(readOnly = true)
	public PageResponse<ConcertRecordResponse> list(long userId, int page, int size) {
		if (page < 0 || size < 1 || size > 50) {
			throw new IllegalArgumentException("Invalid page or size");
		}
		var result = records.findByUserIdOrderByConcertDateDescIdDesc(userId, PageRequest.of(page, size));
		List<Long> ids = result.getContent().stream().map(ConcertRecordEntity::getId).toList();
		if (ids.isEmpty()) {
			return V1PageSupport.toResponse(result, record -> toSummary(record, null, 0));
		}
		Map<Long, ConcertReviewEntity> reviewByRecord = reviewsByRecordId(ids);
		Map<Long, Long> trackCounts = trackCountsByRecordId(ids);
		return V1PageSupport.toResponse(result, record ->
				toSummary(record, reviewByRecord.get(record.getId()), trackCounts.getOrDefault(record.getId(), 0L)));
	}

	@Transactional(readOnly = true)
	public ConcertRecordDetailResponse detail(long userId, long recordId) {
		ConcertRecordEntity record = requireOwnedRecord(userId, recordId);
		ConcertReviewEntity review = reviews.findByConcertRecordIdAndConcertRecordUserId(recordId, userId).orElse(null);
		List<ConcertSetlistTrackEntity> setlist =
				tracks.findByConcertRecordIdAndConcertRecordUserIdOrderByTrackOrderAsc(recordId, userId);
		return toDetail(record, review, setlist);
	}

	private ConcertRecordEntity requireOwnedRecord(long userId, long recordId) {
		ConcertRecordEntity record = records.findById(recordId).orElseThrow(() ->
				new V1ApiException(HttpStatus.NOT_FOUND, "CONCERT_RECORD_NOT_FOUND", "Concert record not found"));
		if (record.getUser().getId() != userId) {
			throw new V1ApiException(HttpStatus.FORBIDDEN, "RESOURCE_ACCESS_DENIED", "Concert record access denied");
		}
		return record;
	}

	private Map<Long, ConcertReviewEntity> reviewsByRecordId(List<Long> recordIds) {
		return reviews.findByConcertRecordIdIn(recordIds).stream()
				.collect(Collectors.toMap(review -> review.getConcertRecord().getId(), Function.identity()));
	}

	private Map<Long, Long> trackCountsByRecordId(List<Long> recordIds) {
		return tracks.countByConcertRecordIds(recordIds).stream()
				.collect(Collectors.toMap(ConcertSetlistTrackRepository.TrackCount::getConcertRecordId,
						ConcertSetlistTrackRepository.TrackCount::getTrackCount));
	}

	private void validateCreateRequest(CreateConcertRecordRequest request, AttendanceStatus status) {
		boolean hasArtistId = request.artistId() != null;
		boolean hasArtistName = request.artistName() != null;
		if (hasArtistId == hasArtistName) {
			throw new IllegalArgumentException("Specify either artistId or artistName");
		}
		if (hasArtistName && request.artistName().isBlank()) {
			throw new IllegalArgumentException("Invalid artistName");
		}
		if (request.concertDate() == null) {
			throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_CONCERT_DATE", "Concert date is required");
		}
		if (status == AttendanceStatus.ATTENDED && request.concertDate().isAfter(LocalDate.ofInstant(clock.instant(), SEOUL))) {
			throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_ATTENDANCE_DATE", "Future concert cannot be attended");
		}
		validatePosterUrl(request.posterImageUrl());
	}

	private static void validatePosterUrl(String value) {
		if (value == null) {
			return;
		}
		URI url = URI.create(value);
		if (url.getHost() == null || !("http".equalsIgnoreCase(url.getScheme())
				|| "https".equalsIgnoreCase(url.getScheme()))) {
			throw new IllegalArgumentException("posterImageUrl must be an HTTP(S) URL");
		}
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}

	private static ConcertRecordResponse toSummary(ConcertRecordEntity record, ConcertReviewEntity review, long trackCount) {
		ConcertReviewPreviewResponse preview = review == null ? null
				: new ConcertReviewPreviewResponse(review.getRating(), preview(review.getContent()));
		return new ConcertRecordResponse(record.getId(), record.getConcertName(), artist(record),
				record.getConcertDate(), time(record.getStartTime()), record.getSessionLabel(),
				record.getAttendanceStatus(), record.getVenue(), record.getSeat(), record.getPosterImageUrl(),
				preview, Math.toIntExact(trackCount), record.getCreatedAt().atOffset(ZoneOffset.UTC),
				record.getUpdatedAt().atOffset(ZoneOffset.UTC));
	}

	private static ConcertRecordDetailResponse toDetail(ConcertRecordEntity record, ConcertReviewEntity review,
			List<ConcertSetlistTrackEntity> setlist) {
		ConcertReviewResponse reviewResponse = review == null ? null
				: new ConcertReviewResponse(review.getRating(), review.getContent(), review.getUpdatedAt().atOffset(ZoneOffset.UTC));
		return new ConcertRecordDetailResponse(record.getId(), record.getConcertName(), artist(record),
				record.getConcertDate(), time(record.getStartTime()), record.getSessionLabel(),
				record.getAttendanceStatus(), record.getVenue(), record.getSeat(), record.getPosterImageUrl(),
				reviewResponse, setlist.stream().map(track -> new SetlistTrack(track.getTrackOrder(), track.getTitle(),
					track.getArtistName(), track.isEncore(), track.getMemo())).toList(),
				record.getCreatedAt().atOffset(ZoneOffset.UTC), record.getUpdatedAt().atOffset(ZoneOffset.UTC));
	}

	private static ConcertArtistResponse artist(ConcertRecordEntity record) {
		return new ConcertArtistResponse(record.getArtist() == null ? null : record.getArtist().getId(),
				record.getArtistName());
	}

	private static String time(LocalTime value) {
		return value == null ? null : value.toString();
	}

	private static String preview(String content) {
		return content.codePointCount(0, content.length()) <= 100
				? content : content.substring(0, content.offsetByCodePoints(0, 100));
	}
}
