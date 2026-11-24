package com.discpedia.service.v1;

import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1P2MarketDtos.MarketAlbumSnapshotResponse;
import com.discpedia.dto.v1.V1P2MarketDtos.PriceAlertResponse;
import com.discpedia.entity.PriceAlertEntity;
import com.discpedia.repository.PriceAlertRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class V1PriceAlertService {

	private final PriceAlertRepository alerts;

	@Transactional(readOnly = true)
	public PageResponse<PriceAlertResponse> list(long userId, Boolean active, int page, int size) {
		var order = Sort.by(Sort.Direction.DESC, "updatedAt", "id");
		var result = alerts.findForUser(userId, active,
				PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), order));
		return V1PageSupport.toResponse(result, V1PriceAlertService::response);
	}

	private static PriceAlertResponse response(PriceAlertEntity alert) {
		var album = new MarketAlbumSnapshotResponse(
				alert.getAlbumId(), alert.getAlbumTitle(), alert.getAlbumArtist(), alert.getAlbumCoverUrl());
		return new PriceAlertResponse(alert.getId(), album, alert.getCondition(), alert.getTargetPrice(),
				alert.getChangeRateThreshold(), alert.getRepeatPolicy(), alert.isActive(),
				utc(alert.getLastTriggeredAt()), utc(alert.getCreatedAt()), utc(alert.getUpdatedAt()));
	}

	private static OffsetDateTime utc(Instant instant) {
		return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
	}
}
