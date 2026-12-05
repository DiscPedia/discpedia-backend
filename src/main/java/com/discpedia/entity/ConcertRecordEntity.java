package com.discpedia.entity;

import com.discpedia.dto.v1.P2ApiEnums.AttendanceStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "concert_records",
		uniqueConstraints = @UniqueConstraint(name = "uk_concert_records_user_performance_session",
				columnNames = {"user_id", "concert_name_key", "concert_date", "venue_key", "session_key"}),
		indexes = @Index(name = "ix_concert_records_user_date", columnList = "user_id, concert_date, id"))
public class ConcertRecordEntity {

	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, updatable = false)
	private UserEntity user;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "artist_id")
	private ArtistEntity artist;

	@Column(name = "artist_name", nullable = false, length = 150)
	private String artistName;

	@Column(name = "concert_name", nullable = false, length = 200)
	private String concertName;

	@Column(name = "concert_name_key", nullable = false, length = 200)
	private String concertNameKey;

	@Column(name = "concert_date", nullable = false)
	private LocalDate concertDate;

	@Column(name = "start_time")
	private LocalTime startTime;

	@Column(name = "session_label", length = 100)
	private String sessionLabel;

	@Column(name = "session_key", nullable = false, length = 102)
	private String sessionKey;

	@Enumerated(EnumType.STRING)
	@Column(name = "attendance_status", nullable = false, length = 20)
	private AttendanceStatus attendanceStatus;

	@Column(nullable = false, length = 200)
	private String venue;

	@Column(name = "venue_key", nullable = false, length = 200)
	private String venueKey;

	@Column(length = 200)
	private String seat;

	@Column(name = "poster_image_url", length = 1000)
	private String posterImageUrl;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	public static ConcertRecordEntity create(UserEntity user, ArtistEntity artist, String artistName,
			String concertName, LocalDate concertDate, LocalTime startTime, String sessionLabel,
			AttendanceStatus attendanceStatus, String venue, String seat, String posterImageUrl, Instant now) {
		var record = new ConcertRecordEntity();
		record.user = user;
		record.changeArtist(artist, artistName, now);
		record.update(concertName, concertDate, startTime, sessionLabel, attendanceStatus,
				venue, seat, posterImageUrl, now);
		record.createdAt = now;
		return record;
	}

	public void changeArtist(ArtistEntity artist, String artistName, Instant now) {
		this.artist = artist;
		this.artistName = artist == null ? artistName : artist.getDisplayName();
		this.updatedAt = now;
	}

	public void update(String concertName, LocalDate concertDate, LocalTime startTime, String sessionLabel,
			AttendanceStatus attendanceStatus, String venue, String seat, String posterImageUrl, Instant now) {
		this.concertName = concertName;
		this.concertNameKey = normalizeKey(concertName);
		this.concertDate = concertDate;
		this.startTime = startTime;
		this.sessionLabel = sessionLabel;
		this.sessionKey = sessionKey(startTime, sessionLabel);
		this.attendanceStatus = attendanceStatus;
		this.venue = venue;
		this.venueKey = normalizeKey(venue);
		this.seat = seat;
		this.posterImageUrl = posterImageUrl;
		this.updatedAt = now;
	}

	public static String sessionKey(LocalTime startTime, String sessionLabel) {
		if (startTime != null) {
			return "T:" + startTime.format(TIME_FORMAT);
		}
		return sessionLabel == null || sessionLabel.isBlank() ? "U" : "L:" + normalizeKey(sessionLabel);
	}

	public static String normalizeKey(String value) {
		return value.replaceAll("(?U)\\s+", " ").strip().toLowerCase(Locale.ROOT);
	}
}
