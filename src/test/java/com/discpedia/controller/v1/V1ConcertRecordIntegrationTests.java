package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.discpedia.dto.v1.P2ApiEnums.AttendanceStatus;
import com.discpedia.entity.ArtistEntity;
import com.discpedia.entity.ConcertRecordEntity;
import com.discpedia.entity.ConcertReviewEntity;
import com.discpedia.entity.ConcertSetlistTrackEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.ArtistRepository;
import com.discpedia.repository.ConcertRecordRepository;
import com.discpedia.repository.ConcertReviewRepository;
import com.discpedia.repository.ConcertSetlistTrackRepository;
import com.discpedia.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class V1ConcertRecordIntegrationTests {

	private static final Instant NOW = Instant.parse("2026-12-05T00:00:00Z");
	private static final String BASE = "/api/v1/concert-records";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private UserRepository users;

	@Autowired
	private ArtistRepository artists;

	@Autowired
	private ConcertRecordRepository records;

	@Autowired
	private ConcertReviewRepository reviews;

	@Autowired
	private ConcertSetlistTrackRepository tracks;

	@MockitoBean
	private Clock clock;

	@Autowired
	private EntityManager entityManager;

	@BeforeEach
	void setUp() {
		when(clock.instant()).thenReturn(NOW);
	}

	@Test
	void createsPlannedRecordWithArtistSnapshotAndReadsItBack() throws Exception {
		UserEntity owner = user("concert-create");
		ArtistEntity artist = artists.save(ArtistEntity.create("hanroro", "한로로", "ㅎ"));
		String body = """
				{"artistId":%d,"concertName":"한로로 단독 공연","concertDate":"2026-12-12",
				 "startTime":"19:00","sessionLabel":"2회차","venue":"올림픽홀",
				 "posterImageUrl":"https://example.com/poster.jpg"}
				""".formatted(artist.getId());
		String response = create(owner, body)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.artist.artistId").value(artist.getId()))
				.andExpect(jsonPath("$.data.artist.name").value("한로로"))
				.andExpect(jsonPath("$.data.attendanceStatus").value("PLANNED"))
				.andExpect(jsonPath("$.data.startTime").value("19:00"))
				.andExpect(jsonPath("$.data.sessionLabel").value("2회차"))
				.andExpect(jsonPath("$.data.review").doesNotExist())
				.andExpect(jsonPath("$.data.setlist").isEmpty())
				.andReturn().getResponse().getContentAsString();
		int id = JsonPath.read(response, "$.data.concertRecordId");

		mvc.perform(get(BASE + "/{id}", id).with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.concertName").value("한로로 단독 공연"));
	}

	@Test
	void rejectsInvalidArtistSelectionDateTimeAndPoster() throws Exception {
		UserEntity owner = user("concert-invalid");
		create(owner, """
				{"artistId":1,"artistName":"직접 입력","concertName":"공연","concertDate":"2026-12-12","venue":"공연장"}
				""")
				.andExpect(status().isBadRequest());
		create(owner, """
				{"artistName":"직접 입력","concertName":"공연","venue":"공연장"}
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.data.errorCode").value("INVALID_CONCERT_DATE"));
		create(owner, """
				{"artistName":"직접 입력","concertName":"공연","concertDate":"2026-02-30","venue":"공연장"}
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.data.errorCode").value("INVALID_CONCERT_DATE"));
		create(owner, """
				{"artistName":"직접 입력","concertName":"공연","concertDate":"2026-12-12",
				 "attendanceStatus":"ATTENDED","venue":"공연장"}
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.data.errorCode").value("INVALID_ATTENDANCE_DATE"));
		create(owner, """
				{"artistName":"직접 입력","concertName":"공연","concertDate":"2026-12-12",
				 "startTime":"19:30:00","venue":"공연장"}
				""")
				.andExpect(status().isBadRequest());
		create(owner, """
				{"artistName":"직접 입력","concertName":"공연","concertDate":"2026-12-12",
				 "venue":"공연장","posterImageUrl":"data:image/png;base64,abc"}
				""")
				.andExpect(status().isBadRequest());
	}

	@Test
	void usesKoreanDateWhenMarkingTodayAsAttended() throws Exception {
		when(clock.instant()).thenReturn(Instant.parse("2026-12-04T16:00:00Z"));
		UserEntity owner = user("concert-korean-date");
		create(owner, """
				{"artistName":"직접 입력","concertName":"오늘 공연","concertDate":"2026-12-05",
				 "attendanceStatus":"ATTENDED","venue":"공연장"}
				""")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.attendanceStatus").value("ATTENDED"));
	}

	@Test
	void rejectsDuplicateButAllowsAnotherSession() throws Exception {
		UserEntity owner = user("concert-duplicate-api");
		create(owner, """
				{"artistName":"첫 아티스트","concertName":" Indie  Live ","concertDate":"2026-12-12",
				 "sessionLabel":"1회차","venue":"Olympic Hall"}
				""").andExpect(status().isCreated());
		create(owner, """
				{"artistName":"다른 아티스트","concertName":"indie live","concertDate":"2026-12-12",
				 "sessionLabel":"1회차","venue":" olympic hall "}
				""")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.data.errorCode").value("CONCERT_RECORD_ALREADY_EXISTS"));
		create(owner, """
				{"artistName":"첫 아티스트","concertName":"indie live","concertDate":"2026-12-12",
				 "sessionLabel":"2회차","venue":"Olympic Hall"}
				""").andExpect(status().isCreated());
	}

	@Test
	void normalizesUnicodeWhitespaceForDuplicates() throws Exception {
		UserEntity owner = user("concert-unicode-space");
		create(owner, """
				{"artistName":"아티스트","concertName":"Indie\\u2003Live","concertDate":"2026-12-12","venue":"공연장"}
				""").andExpect(status().isCreated());
		create(owner, """
				{"artistName":"아티스트","concertName":"Indie Live","concertDate":"2026-12-12","venue":"공연장"}
				""")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.data.errorCode").value("CONCERT_RECORD_ALREADY_EXISTS"));
	}

	@Test
	void listsOnlyOwnersRecordsInDateOrderWithReviewPreviewAndTrackCount() throws Exception {
		UserEntity owner = user("concert-list-owner");
		UserEntity other = user("concert-list-other");
		ConcertRecordEntity older = record(owner, "오래된 공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		ConcertRecordEntity newer = record(owner, "최근 공연", LocalDate.of(2026, 10, 1), AttendanceStatus.ATTENDED);
		record(other, "다른 사람 공연", LocalDate.of(2026, 11, 1), AttendanceStatus.ATTENDED);
		reviews.save(ConcertReviewEntity.create(newer, 5, "좋은 공연", NOW));
		tracks.save(ConcertSetlistTrackEntity.create(newer, 1, "첫 곡", null, false, null));

		mvc.perform(get(BASE).param("page", "0").param("size", "1")
				.with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalItems").value(2))
				.andExpect(jsonPath("$.data.hasNext").value(true))
				.andExpect(jsonPath("$.data.items[0].concertRecordId").value(newer.getId()))
				.andExpect(jsonPath("$.data.items[0].review.contentPreview").value("좋은 공연"))
				.andExpect(jsonPath("$.data.items[0].setlistTrackCount").value(1));
		mvc.perform(get(BASE).param("page", "1").param("size", "1")
				.with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].concertRecordId").value(older.getId()));
	}

	@Test
	void reviewPreviewDoesNotSplitEmoji() throws Exception {
		UserEntity owner = user("concert-review-preview");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		reviews.save(ConcertReviewEntity.create(record, 5, "a".repeat(99) + "😀" + "나머지", NOW));

		mvc.perform(get(BASE).with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].review.contentPreview").value("a".repeat(99) + "😀"));
	}

	@Test
	void detailKeepsContentForPlannedRecordAndRejectsOtherUsers() throws Exception {
		UserEntity owner = user("concert-detail-owner");
		UserEntity other = user("concert-detail-other");
		ConcertRecordEntity record = record(owner, "기록된 공연", LocalDate.of(2026, 9, 1), AttendanceStatus.PLANNED);
		reviews.save(ConcertReviewEntity.create(record, 4, "보존된 후기", NOW));
		tracks.save(ConcertSetlistTrackEntity.create(record, 1, "첫 곡", null, false, null));

		mvc.perform(get(BASE + "/{id}", record.getId()).with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.attendanceStatus").value("PLANNED"))
				.andExpect(jsonPath("$.data.review.content").value("보존된 후기"))
				.andExpect(jsonPath("$.data.setlist[0].title").value("첫 곡"));
		mvc.perform(get(BASE + "/{id}", record.getId()).with(jwt().jwt(j -> j.subject(other.getId().toString()))))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.data.errorCode").value("RESOURCE_ACCESS_DENIED"));
		mvc.perform(get(BASE + "/999999").with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.data.errorCode").value("CONCERT_RECORD_NOT_FOUND"));
	}

	@Test
	void updatesOnlyProvidedFieldsAndKeepsReviewAndSetlist() throws Exception {
		UserEntity owner = user("concert-update");
		ConcertRecordEntity record = record(owner, "기존 공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		reviews.save(ConcertReviewEntity.create(record, 5, "보존할 후기", NOW));
		tracks.save(ConcertSetlistTrackEntity.create(record, 1, "첫 곡", null, false, null));
		update(owner, record, """
				{"concertName":"수정 공연","attendanceStatus":"PLANNED","seat":"A석","posterImageUrl":"https://example.com/a.jpg"}
				""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.concertName").value("수정 공연"))
				.andExpect(jsonPath("$.data.artist.name").value("한로로"))
				.andExpect(jsonPath("$.data.venue").value("올림픽홀"))
				.andExpect(jsonPath("$.data.review.content").value("보존할 후기"))
				.andExpect(jsonPath("$.data.setlist[0].title").value("첫 곡"));
		update(owner, record, """
				{"startTime":null,"sessionLabel":null,"seat":null,"posterImageUrl":null,"attendanceStatus":"ATTENDED"}
				""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.startTime").doesNotExist())
				.andExpect(jsonPath("$.data.seat").doesNotExist())
				.andExpect(jsonPath("$.data.posterImageUrl").doesNotExist())
				.andExpect(jsonPath("$.data.review.content").value("보존할 후기"));
	}

	@Test
	void changesArtistAndAllowsSameRecordButRejectsDuplicateSession() throws Exception {
		UserEntity owner = user("concert-update-artist");
		ConcertRecordEntity first = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		ConcertRecordEntity second = records.save(ConcertRecordEntity.create(owner, null, "아티스트", "공연",
				first.getConcertDate(), LocalTime.of(20, 0), null, AttendanceStatus.ATTENDED, "올림픽홀", null, null, NOW));
		ArtistEntity artist = artists.save(ArtistEntity.create("update-artist", "새 아티스트", "ㅅ"));
		update(owner, first, "{\"artistId\":%d}".formatted(artist.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.artist.name").value("새 아티스트"));
		update(owner, first, "{\"artistName\":\"직접 입력\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.artist.artistId").doesNotExist())
				.andExpect(jsonPath("$.data.artist.name").value("직접 입력"));
		update(owner, first, "{\"startTime\":\"20:00\"}")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.data.errorCode").value("CONCERT_RECORD_ALREADY_EXISTS"));
		assertThat(first.getStartTime()).isEqualTo(LocalTime.of(19, 0));
		assertThat(second.getStartTime()).isEqualTo(LocalTime.of(20, 0));
	}

	@Test
	void rejectsInvalidPatches() throws Exception {
		UserEntity owner = user("concert-update-invalid");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		for (String body : List.of("[]", "{\"concertName\":null}", "{\"venue\":\" \"}",
				"{\"attendanceStatus\":null}", "{\"attendanceStatus\":\"UNKNOWN\"}",
				"{\"artistId\":1,\"artistName\":\"둘 다\"}", "{\"artistName\":null}",
				"{\"artistId\":0}", "{\"artistId\":1.5}", "{\"seat\":123}",
				"{\"startTime\":\"25:00\"}", "{\"posterImageUrl\":\"data:image/png;base64,abc\"}",
				"{\"concertName\":\"" + "가".repeat(201) + "\"}")) {
			update(owner, record, body).andExpect(status().isBadRequest());
		}
		for (String body : List.of("{\"concertDate\":null}", "{\"concertDate\":\"2026-02-30\"}", "{\"concertDate\":20260901}")) {
			update(owner, record, body)
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.data.errorCode").value("INVALID_CONCERT_DATE"));
		}
		update(owner, record, "{\"concertDate\":\"2026-12-12\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.data.errorCode").value("INVALID_ATTENDANCE_DATE"));
		update(owner, record, "{\"artistId\":9223372036854775807}")
				.andExpect(status().isNotFound());
	}

	@Test
	void enforcesOwnerAndDeletesRelatedContent() throws Exception {
		UserEntity owner = user("concert-delete-owner");
		UserEntity other = user("concert-delete-other");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		Long reviewId = reviews.save(ConcertReviewEntity.create(record, 5, "후기", NOW)).getId();
		Long trackId = tracks.save(ConcertSetlistTrackEntity.create(record, 1, "첫 곡", null, false, null)).getId();
		update(other, record, "{\"seat\":\"A\"}").andExpect(status().isForbidden());
		mvc.perform(delete(BASE + "/{id}", record.getId()).with(jwt().jwt(j -> j.subject(other.getId().toString()))))
				.andExpect(status().isForbidden());
		mvc.perform(patch(BASE + "/999999").with(jwt().jwt(j -> j.subject(owner.getId().toString())))
				.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isNotFound());
		mvc.perform(delete(BASE + "/{id}", record.getId()).with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").doesNotExist());
		entityManager.flush();
		entityManager.clear();
		assertThat(records.findById(record.getId())).isEmpty();
		assertThat(reviews.findById(reviewId)).isEmpty();
		assertThat(tracks.findById(trackId)).isEmpty();
		mvc.perform(delete(BASE + "/{id}", record.getId()).with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isNotFound());
	}

	@Test
	// H2 counts UTF-16 units, so an emoji needs two column units in this boundary test.
	@Sql(statements = "ALTER TABLE concert_reviews ALTER COLUMN content SET DATA TYPE VARCHAR(10000)")
	void savesAndReplacesReviewAndExposesItInReads() throws Exception {
		UserEntity owner = user("concert-review");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		saveReview(owner, record, "{\"rating\":1,\"content\":\"첫 후기\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.rating").value(1))
				.andExpect(jsonPath("$.data.updatedAt").value(NOW.toString()));
		ConcertReviewEntity first = reviews.findByConcertRecordIdAndConcertRecordUserId(record.getId(), owner.getId()).orElseThrow();
		Instant later = NOW.plusSeconds(60);
		when(clock.instant()).thenReturn(later);
		String content = "가".repeat(4999) + "😀";
		saveReview(owner, record, "{\"rating\":5,\"content\":\"" + content + "\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.rating").value(5))
				.andExpect(jsonPath("$.data.content").value(content))
				.andExpect(jsonPath("$.data.updatedAt").value(later.toString()));
		entityManager.flush();
		entityManager.clear();
		ConcertReviewEntity saved = reviews.findByConcertRecordIdAndConcertRecordUserId(record.getId(), owner.getId()).orElseThrow();
		assertThat(saved.getId()).isEqualTo(first.getId());
		assertThat(saved.getCreatedAt()).isEqualTo(NOW);
		assertThat(saved.getContent()).isEqualTo(content);
		mvc.perform(get(BASE + "/{id}", record.getId()).with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.review.content").value(content));
		mvc.perform(get(BASE).with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].review.contentPreview").value("가".repeat(100)));
	}

	@Test
	void rejectsInvalidReviews() throws Exception {
		UserEntity owner = user("concert-review-invalid");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		for (String body : List.of("{}", "{\"rating\":null,\"content\":\"후기\"}", "{\"rating\":0,\"content\":\"후기\"}",
				"{\"rating\":6,\"content\":\"후기\"}", "{\"rating\":1.5,\"content\":\"후기\"}",
				"{\"rating\":\"5\",\"content\":\"후기\"}", "{\"rating\":5,\"content\":123}",
				"{\"rating\":5}", "{\"rating\":5,\"content\":null}", "{\"rating\":5,\"content\":\"\"}",
				"{\"rating\":5,\"content\":\" \"}", "{\"rating\":5,\"content\":\"" + "가".repeat(5000) + "😀\"}")) {
			saveReview(owner, record, body).andExpect(status().isBadRequest());
		}
		assertThat(reviews.findByConcertRecordIdAndConcertRecordUserId(record.getId(), owner.getId())).isEmpty();
	}

	@Test
	void rejectsReviewChangesOnPlannedRecordsAndPreservesExistingReview() throws Exception {
		UserEntity owner = user("concert-review-planned");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		saveReview(owner, record, "{\"rating\":5,\"content\":\"보존할 후기\"}").andExpect(status().isOk());
		update(owner, record, "{\"attendanceStatus\":\"PLANNED\"}").andExpect(status().isOk());
		saveReview(owner, record, "{\"rating\":1,\"content\":\"변경할 후기\"}")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.data.errorCode").value("CONCERT_RECORD_NOT_ATTENDED"));
		deleteReview(owner, record)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.data.errorCode").value("CONCERT_RECORD_NOT_ATTENDED"));
		update(owner, record, "{\"attendanceStatus\":\"ATTENDED\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.review.content").value("보존할 후기"));
	}

	@Test
	void enforcesReviewOwnershipAndMissingRecord() throws Exception {
		UserEntity owner = user("concert-review-owner");
		UserEntity other = user("concert-review-other");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		saveReview(other, record, "{\"rating\":5,\"content\":\"후기\"}")
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.data.errorCode").value("RESOURCE_ACCESS_DENIED"));
		deleteReview(other, record)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.data.errorCode").value("RESOURCE_ACCESS_DENIED"));
		mvc.perform(put(BASE + "/999999/review").with(jwt().jwt(j -> j.subject(owner.getId().toString())))
						.contentType(MediaType.APPLICATION_JSON).content("{\"rating\":5,\"content\":\"후기\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.data.errorCode").value("CONCERT_RECORD_NOT_FOUND"));
		mvc.perform(delete(BASE + "/999999/review").with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.data.errorCode").value("CONCERT_RECORD_NOT_FOUND"));
	}

	@Test
	void deletesReviewIdempotentlyAndKeepsRecordAndSetlist() throws Exception {
		UserEntity owner = user("concert-review-delete");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		Long trackId = tracks.save(ConcertSetlistTrackEntity.create(record, 1, "곡", null, false, null)).getId();
		saveReview(owner, record, "{\"rating\":5,\"content\":\"후기\"}").andExpect(status().isOk());
		deleteReview(owner, record).andExpect(status().isOk()).andExpect(jsonPath("$.data").doesNotExist());
		deleteReview(owner, record).andExpect(status().isOk());
		entityManager.flush();
		entityManager.clear();
		assertThat(reviews.findByConcertRecordIdAndConcertRecordUserId(record.getId(), owner.getId())).isEmpty();
		assertThat(records.findById(record.getId())).isPresent();
		assertThat(tracks.findById(trackId)).isPresent();
	}

	@Test
	void replacesSetlistInOrderWithDefaultsAndClearsIt() throws Exception {
		UserEntity owner = user("concert-setlist");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		reviews.save(ConcertReviewEntity.create(record, 5, "후기", NOW));
		saveSetlist(owner, record, """
				{"tracks":[{"order":2,"title":"입춘","artistName":"커버 아티스트","encore":true,"memo":"앙코르"},
				           {"order":1,"title":"입춘"}]}
				""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(2))
				.andExpect(jsonPath("$.data[0].order").value(1))
				.andExpect(jsonPath("$.data[0].artistName").value("한로로"))
				.andExpect(jsonPath("$.data[0].encore").value(false))
				.andExpect(jsonPath("$.data[0].memo").doesNotExist())
				.andExpect(jsonPath("$.data[1].encore").value(true))
				.andExpect(jsonPath("$.data[1].artistName").value("커버 아티스트"));
		saveSetlist(owner, record, "{\"tracks\":[{\"order\":1,\"title\":\"새 곡\"}]}").andExpect(status().isOk());
		entityManager.flush();
		entityManager.clear();
		mvc.perform(get(BASE + "/{id}", record.getId()).with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.setlist.length()").value(1))
				.andExpect(jsonPath("$.data.setlist[0].title").value("새 곡"))
				.andExpect(jsonPath("$.data.review.content").value("후기"));
		mvc.perform(get(BASE).with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].setlistTrackCount").value(1));
		saveSetlist(owner, record, "{\"tracks\":[]}").andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
		saveSetlist(owner, record, "{\"tracks\":[]}").andExpect(status().isOk());
		entityManager.flush();
		assertThat(tracks.findByConcertRecordIdAndConcertRecordUserIdOrderByTrackOrderAsc(record.getId(), owner.getId())).isEmpty();
		assertThat(records.findById(record.getId())).isPresent();
		assertThat(reviews.findByConcertRecordIdAndConcertRecordUserId(record.getId(), owner.getId())).isPresent();
	}

	@Test
	void acceptsHundredTracksAndLongArtistSnapshot() throws Exception {
		UserEntity owner = user("concert-setlist-max");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		ArtistEntity artist = artists.save(ArtistEntity.create("setlist-artist", "가".repeat(150), "ㄱ"));
		record.changeArtist(artist, null, NOW);
		String entries = IntStream.rangeClosed(1, 100)
				.mapToObj(order -> "{\"order\":%d,\"title\":\"%s\"}".formatted(order, "가".repeat(200)))
				.collect(Collectors.joining(","));
		saveSetlist(owner, record, "{\"tracks\":[" + entries + "]}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(100))
				.andExpect(jsonPath("$.data[99].order").value(100))
				.andExpect(jsonPath("$.data[0].artistName").value("가".repeat(150)));
		entityManager.flush();
		assertThat(tracks.findByConcertRecordIdAndConcertRecordUserIdOrderByTrackOrderAsc(record.getId(), owner.getId())).hasSize(100);
	}

	@Test
	// H2 counts UTF-16 units in VARCHAR limits, while MySQL counts characters.
	@Sql(statements = {
			"ALTER TABLE concert_setlist_tracks ALTER COLUMN title SET DATA TYPE VARCHAR(400)",
			"ALTER TABLE concert_setlist_tracks ALTER COLUMN artist_name SET DATA TYPE VARCHAR(300)",
			"ALTER TABLE concert_setlist_tracks ALTER COLUMN memo SET DATA TYPE VARCHAR(1000)"
	})
	void acceptsUnicodeSetlistLimitsAndRejectsOverflow() throws Exception {
		UserEntity owner = user("concert-setlist-unicode");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		String title = "😀".repeat(200);
		String artist = "😀".repeat(100);
		String memo = "😀".repeat(500);
		saveSetlist(owner, record, """
				{"tracks":[{"order":1,"title":"%s","artistName":"%s","memo":"%s"}]}
				""".formatted(title, artist, memo))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].title").value(title))
				.andExpect(jsonPath("$.data[0].artistName").value(artist))
				.andExpect(jsonPath("$.data[0].memo").value(memo));
		entityManager.flush();
		entityManager.clear();
		mvc.perform(get(BASE + "/{id}", record.getId()).with(jwt().jwt(j -> j.subject(owner.getId().toString()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.setlist[0].title").value(title))
				.andExpect(jsonPath("$.data.setlist[0].artistName").value(artist))
				.andExpect(jsonPath("$.data.setlist[0].memo").value(memo));
		for (String entry : List.of("{\"order\":1,\"title\":\"" + title + "😀\"}",
				"{\"order\":1,\"title\":\"곡\",\"artistName\":\"" + artist + "😀\"}",
				"{\"order\":1,\"title\":\"곡\",\"memo\":\"" + memo + "😀\"}")) {
			saveSetlist(owner, record, "{\"tracks\":[" + entry + "]}").andExpect(status().isBadRequest());
		}
		assertThat(tracks.findByConcertRecordIdAndConcertRecordUserIdOrderByTrackOrderAsc(record.getId(), owner.getId()))
				.extracting(ConcertSetlistTrackEntity::getTitle).containsExactly(title);
	}

	@Test
	void rejectsInvalidSetlistsAndKeepsExistingTracks() throws Exception {
		UserEntity owner = user("concert-setlist-invalid");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		tracks.save(ConcertSetlistTrackEntity.create(record, 1, "보존할 곡", null, false, null));
		for (String entry : List.of("null", "{}", "{\"order\":1}", "{\"order\":0,\"title\":\"곡\"}",
				"{\"order\":1.5,\"title\":\"곡\"}", "{\"order\":\"1\",\"title\":\"곡\"}",
				"{\"order\":2147483648,\"title\":\"곡\"}", "{\"order\":1,\"title\":123}",
				"{\"order\":1,\"title\":\" \"}", "{\"order\":1,\"title\":\"" + "가".repeat(201) + "\"}",
				"{\"order\":1,\"title\":\"곡\",\"artistName\":\"" + "가".repeat(101) + "\"}",
				"{\"order\":1,\"title\":\"곡\",\"memo\":\"" + "가".repeat(501) + "\"}",
				"{\"order\":1,\"title\":\"곡\",\"artistName\":123}",
				"{\"order\":1,\"title\":\"곡\",\"memo\":123}", "{\"order\":1,\"title\":\"곡\",\"encore\":\"false\"}")) {
			saveSetlist(owner, record, "{\"tracks\":[" + entry + "]}").andExpect(status().isBadRequest());
		}
		String first = "{\"order\":1,\"title\":\"곡\"}";
		for (String body : List.of("{}", "{\"tracks\":null}", "{\"tracks\":{}}",
				"{\"tracks\":[{\"order\":2,\"title\":\"곡\"}]}", "{\"tracks\":[" + first + "," + first + "]}",
				"{\"tracks\":[" + String.join(",", java.util.Collections.nCopies(101, first)) + "]}")) {
			saveSetlist(owner, record, body).andExpect(status().isBadRequest());
		}
		assertThat(tracks.findByConcertRecordIdAndConcertRecordUserIdOrderByTrackOrderAsc(record.getId(), owner.getId()))
				.extracting(ConcertSetlistTrackEntity::getTitle).containsExactly("보존할 곡");
	}

	@Test
	void enforcesSetlistOwnerAttendanceAndRecordExistence() throws Exception {
		UserEntity owner = user("concert-setlist-owner");
		UserEntity other = user("concert-setlist-other");
		ConcertRecordEntity record = record(owner, "공연", LocalDate.of(2026, 9, 1), AttendanceStatus.ATTENDED);
		tracks.save(ConcertSetlistTrackEntity.create(record, 1, "보존할 곡", null, false, null));
		saveSetlist(other, record, "{\"tracks\":[]}")
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.data.errorCode").value("RESOURCE_ACCESS_DENIED"));
		update(owner, record, "{\"attendanceStatus\":\"PLANNED\"}").andExpect(status().isOk());
		saveSetlist(owner, record, "{\"tracks\":[]}")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.data.errorCode").value("CONCERT_RECORD_NOT_ATTENDED"));
		update(owner, record, "{\"attendanceStatus\":\"ATTENDED\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.setlist[0].title").value("보존할 곡"));
		mvc.perform(put(BASE + "/999999/setlist").with(jwt().jwt(j -> j.subject(owner.getId().toString())))
						.contentType(MediaType.APPLICATION_JSON).content("{\"tracks\":[]}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.data.errorCode").value("CONCERT_RECORD_NOT_FOUND"));
	}

	private ResultActions saveSetlist(UserEntity user, ConcertRecordEntity record, String body) throws Exception {
		return mvc.perform(put(BASE + "/{id}/setlist", record.getId()).with(jwt().jwt(j -> j.subject(user.getId().toString())))
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions saveReview(UserEntity user, ConcertRecordEntity record, String body) throws Exception {
		return mvc.perform(put(BASE + "/{id}/review", record.getId()).with(jwt().jwt(j -> j.subject(user.getId().toString())))
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions deleteReview(UserEntity user, ConcertRecordEntity record) throws Exception {
		return mvc.perform(delete(BASE + "/{id}/review", record.getId()).with(jwt().jwt(j -> j.subject(user.getId().toString()))));
	}

	private ResultActions update(UserEntity user, ConcertRecordEntity record, String body) throws Exception {
		return mvc.perform(patch(BASE + "/{id}", record.getId()).with(jwt().jwt(j -> j.subject(user.getId().toString())))
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions create(UserEntity user, String body) throws Exception {
		return mvc.perform(post(BASE).with(jwt().jwt(j -> j.subject(user.getId().toString())))
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private UserEntity user(String providerId) {
		return users.save(UserEntity.oauth("kakao", providerId, null, providerId, null));
	}

	private ConcertRecordEntity record(UserEntity user, String name, LocalDate date, AttendanceStatus status) {
		return records.save(ConcertRecordEntity.create(user, null, "한로로", name, date,
				LocalTime.of(19, 0), null, status, "올림픽홀", null, null, NOW));
	}
}
