package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "concert_setlist_tracks",
		indexes = @Index(name = "ix_concert_setlist_record_order", columnList = "concert_record_id, track_order"))
public class ConcertSetlistTrackEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "concert_record_id", nullable = false, updatable = false)
	private ConcertRecordEntity concertRecord;

	@Column(name = "track_order", nullable = false)
	private int trackOrder;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(name = "artist_name", length = 100)
	private String artistName;

	@Column(nullable = false)
	private boolean encore;

	@Column(length = 500)
	private String memo;

	public static ConcertSetlistTrackEntity create(ConcertRecordEntity record, int order, String title,
			String artistName, boolean encore, String memo) {
		var track = new ConcertSetlistTrackEntity();
		track.concertRecord = record;
		track.trackOrder = order;
		track.title = title;
		track.artistName = artistName == null ? record.getArtistName() : artistName;
		track.encore = encore;
		track.memo = memo;
		return track;
	}
}
