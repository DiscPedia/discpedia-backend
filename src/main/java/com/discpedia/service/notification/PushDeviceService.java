package com.discpedia.service.notification;

import com.discpedia.dto.v1.P2ApiEnums.PushPlatform;
import com.discpedia.dto.v1.V1NotificationDtos.PushDeviceResponse;
import com.discpedia.dto.v1.V1NotificationDtos.RegisterPushDeviceRequest;
import com.discpedia.entity.PushDeviceEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.PushDeviceRepository;
import com.discpedia.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PushDeviceService {

	private final PushDeviceRepository devices;
	private final UserRepository users;
	private final Clock clock;

	@Transactional
	public Registration register(long userId, RegisterPushDeviceRequest request) {
		validate(request);
		var user = users.findLockedById(userId)
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		var known = devices.findByUserIdAndInstallationId(userId, request.installationId().toString());
		var device = known.orElseGet(() -> PushDeviceEntity.forInstallation(user, request.installationId()));
		String tokenHash = hash(request.token());
		if (devices.findDeviceIdByTokenHash(tokenHash).filter(id -> !Objects.equals(id, device.getId())).isPresent()) {
			throw tokenConflict();
		}
		device.register(request.token(), tokenHash, request.appVersion(), clock.instant().truncatedTo(ChronoUnit.MILLIS));
		try {
			devices.saveAndFlush(device);
		}
		catch (DataIntegrityViolationException ex) {
			// The unique hash also guards registration by another user on a concurrent request.
			throw tokenConflict();
		}
		return new Registration(known.isEmpty(), new PushDeviceResponse(device.getId(), UUID.fromString(device.getInstallationId()),
				PushPlatform.FCM, device.isActive(), device.getUpdatedAt().atOffset(ZoneOffset.UTC)));
	}

	@Transactional
	public void deactivate(long userId, long deviceId) {
		var device = devices.findByIdAndUserId(deviceId, userId)
				.orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "PUSH_DEVICE_NOT_FOUND", "Push device not found"));
		device.deactivate(clock.instant());
	}

	private static void validate(RegisterPushDeviceRequest request) {
		if (request.installationId() == null || request.platform() == null || request.token() == null
				|| request.token().isBlank() || request.token().length() > 2048
				|| request.token().chars().anyMatch(value -> value < 33 || value > 126)
				|| (request.appVersion() != null && request.appVersion().length() > 80)) {
			throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_PUSH_DEVICE", "Invalid push device registration");
		}
		if (request.platform() != PushPlatform.FCM) {
			throw new V1ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_PUSH_PLATFORM", "An FCM registration token is required");
		}
	}

	private static String hash(String token) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 unavailable", ex);
		}
	}

	private static V1ApiException tokenConflict() {
		return new V1ApiException(HttpStatus.CONFLICT, "PUSH_TOKEN_ALREADY_REGISTERED", "Push token already registered");
	}

	public record Registration(boolean created, PushDeviceResponse device) {
	}
}
