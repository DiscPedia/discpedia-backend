package com.discpedia.service.v1;

import com.discpedia.dto.v1.V1ConcertRecordDtos.SaveSetlistRequest;
import com.discpedia.dto.v1.V1ConcertRecordDtos.SetlistTrack;
import com.discpedia.dto.v1.V1ConcertRecordDtos.SetlistTrackRequest;
import com.discpedia.entity.ConcertRecordEntity;
import com.discpedia.entity.ConcertSetlistTrackEntity;
import com.discpedia.repository.ConcertSetlistTrackRepository;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class V1ConcertSetlistService {

	private final V1ConcertRecordService recordService;
	private final ConcertSetlistTrackRepository tracks;

	@Transactional
	public List<SetlistTrack> save(long userId, long recordId, SaveSetlistRequest request) {
		ConcertRecordEntity record = recordService.requireAttendedRecord(userId, recordId);
		List<SetlistTrackRequest> ordered = request.tracks().stream().sorted(Comparator.comparing(SetlistTrackRequest::order)).toList();
		for (int i = 0; i < ordered.size(); i++) {
			if (ordered.get(i).order() != i + 1) {
				throw new IllegalArgumentException("Track order must be consecutive from 1");
			}
		}
		List<ConcertSetlistTrackEntity> replacements = ordered.stream()
				.map(track -> ConcertSetlistTrackEntity.create(record, track.order(), track.title(),
						track.artistName(), Boolean.TRUE.equals(track.encore()), track.memo())).toList();
		tracks.deleteByConcertRecordId(recordId);
		return tracks.saveAll(replacements).stream()
				.map(track -> new SetlistTrack(track.getTrackOrder(), track.getTitle(), track.getArtistName(),
						track.isEncore(), track.getMemo())).toList();
	}
}
