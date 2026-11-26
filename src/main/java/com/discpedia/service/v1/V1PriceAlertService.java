package com.discpedia.service.v1;

import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.P2ApiEnums.PriceAlertCondition;
import com.discpedia.dto.v1.V1P2MarketDtos.CreatePriceAlertRequest;
import com.discpedia.dto.v1.V1P2MarketDtos.MarketAlbumSnapshotResponse;
import com.discpedia.dto.v1.V1P2MarketDtos.PriceAlertResponse;
import com.discpedia.entity.PriceAlertEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.PriceAlertRepository;
import com.discpedia.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Service
@RequiredArgsConstructor
public class V1PriceAlertService {

	private final PriceAlertRepository alerts;
	private final UserRepository users;
	private final V1AlbumService albums;
	private final Clock clock;

	@Transactional(readOnly = true)
	public PageResponse<PriceAlertResponse> list(long userId, Boolean active, int page, int size) {
		var order = Sort.by(Sort.Direction.DESC, "updatedAt", "id");
		var result = alerts.findForUser(userId, active,
				PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), order));
		return V1PageSupport.toResponse(result, V1PriceAlertService::response);
	}

	@Transactional
	public PriceAlertResponse create(long userId, long albumId, CreatePriceAlertRequest request) {
		validate(request.condition(), request.targetPrice(), request.changeRateThreshold());
		if (request.repeatPolicy() == null || request.active() == null) {
			throw invalidCondition();
		}
		var user = users.findById(userId).orElseThrow(
				() -> new V1ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		var album = albums.requireAlbum(albumId);
		var genre = MusicGenre.fromCategory(album.categoryId(), album.categoryName());
		return response(alerts.save(PriceAlertEntity.create(user, albumId, album.title(), album.artist(),
				album.coverUrl(), album.mediaType(), genre, request.condition(), request.targetPrice(),
				request.changeRateThreshold(), request.repeatPolicy(), request.active(), clock.instant())));
	}

	@Transactional
	public PriceAlertResponse update(long userId, long id, JsonNode patch) {
		var alert = ownedAlert(userId, id);
		if (!patch.isObject()) {
			throw invalidCondition();
		}
		var condition = readEnum(patch, "condition", alert.getCondition());
		var repeat = readEnum(patch, "repeatPolicy", alert.getRepeatPolicy());
		var price = patch.has("targetPrice") ? readPrice(patch.get("targetPrice")) : alert.getTargetPrice();
		var rate = patch.has("changeRateThreshold")
				? readRate(patch.get("changeRateThreshold")) : alert.getChangeRateThreshold();
		var active = patch.get("active");
		if (active != null && !active.isBoolean()) {
			throw invalidCondition();
		}
		validate(condition, price, rate);
		alert.update(condition, price, rate, repeat, active == null ? alert.isActive() : active.asBoolean(),
				clock.instant());
		return response(alert);
	}

	@Transactional
	public void delete(long userId, long id) {
		alerts.delete(ownedAlert(userId, id));
	}

	private PriceAlertEntity ownedAlert(long userId, long id) {
		var alert = alerts.findLockedById(id).orElseThrow(
				() -> new V1ApiException(HttpStatus.NOT_FOUND, "PRICE_ALERT_NOT_FOUND", "Price alert not found"));
		if (alert.getUser().getId() != userId) {
			throw new V1ApiException(HttpStatus.FORBIDDEN, "RESOURCE_ACCESS_DENIED", "Price alert access denied");
		}
		return alert;
	}

	private static Integer readPrice(JsonNode value) {
		if (value.isNull()) {
			return null;
		}
		if (!value.isIntegralNumber() || !value.canConvertToInt()) {
			throw invalidCondition();
		}
		return value.asInt();
	}

	private static BigDecimal readRate(JsonNode value) {
		if (value.isNull()) {
			return null;
		}
		if (!value.isNumber()) {
			throw invalidCondition();
		}
		return value.decimalValue();
	}

	private static <E extends Enum<E>> E readEnum(JsonNode patch, String field, E current) {
		var value = patch.get(field);
		if (value == null) {
			return current;
		}
		if (!value.isTextual()) {
			throw invalidCondition();
		}
		try {
			return Enum.valueOf(current.getDeclaringClass(), value.asText());
		}
		catch (IllegalArgumentException ex) {
			throw invalidCondition();
		}
	}

	private static void validate(PriceAlertCondition condition, Integer price, BigDecimal rate) {
		if (condition == null) {
			throw invalidCondition();
		}
		boolean valid = switch (condition) {
			case AT_OR_BELOW, AT_OR_ABOVE -> price != null && price > 0 && rate == null;
			case CHANGE_RATE_UP, CHANGE_RATE_DOWN -> price == null && rate != null
					&& rate.signum() > 0 && rate.compareTo(BigDecimal.valueOf(1000)) <= 0
					&& rate.stripTrailingZeros().scale() <= 18;
		};
		if (!valid) {
			throw invalidCondition();
		}
	}

	private static V1ApiException invalidCondition() {
		return new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_PRICE_ALERT_CONDITION",
				"Invalid price alert condition or threshold");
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
