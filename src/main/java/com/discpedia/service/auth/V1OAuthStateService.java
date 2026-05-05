package com.discpedia.service.auth;

import com.discpedia.config.JwtProperties;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class V1OAuthStateService {

	private static final long STATE_TTL_SECONDS = 600;
	private static final String HMAC_ALGORITHM = "HmacSHA256";

	private final JwtProperties jwtProperties;
	private final Clock clock;

	@Autowired
	public V1OAuthStateService(JwtProperties jwtProperties) {
		this(jwtProperties, Clock.systemUTC());
	}

	V1OAuthStateService(JwtProperties jwtProperties, Clock clock) {
		this.jwtProperties = jwtProperties;
		this.clock = clock;
	}

	public String create(String provider) {
		long expiresAt = Instant.now(clock).plusSeconds(STATE_TTL_SECONDS).getEpochSecond();
		String payload = provider.toLowerCase() + ":" + expiresAt;
		return base64Url(payload.getBytes(StandardCharsets.UTF_8)) + "." + sign(payload);
	}

	public boolean validate(String provider, String state) {
		String[] parts = state.split("\\.", -1);
		if (parts.length != 2) {
			throw invalidState();
		}
		String payload = new String(base64UrlDecode(parts[0]), StandardCharsets.UTF_8);
		if (!constantTimeEquals(sign(payload), parts[1])) {
			throw invalidState();
		}
		String[] values = payload.split(":", -1);
		if (values.length != 2 || !values[0].equals(provider.toLowerCase())) {
			throw invalidState();
		}
		long expiresAt = Long.parseLong(values[1]);
		if (Instant.now(clock).getEpochSecond() > expiresAt) {
			throw invalidState();
		}
		return true;
	}

	private String sign(String payload) {
		try {
			Mac mac = Mac.getInstance(HMAC_ALGORITHM);
			mac.init(new SecretKeySpec(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
			return base64Url(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
		}
		catch (Exception ex) {
			throw new IllegalStateException("Unable to sign OAuth state", ex);
		}
	}

	private static String base64Url(byte[] bytes) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private static byte[] base64UrlDecode(String value) {
		return Base64.getUrlDecoder().decode(value);
	}

	private static boolean constantTimeEquals(String left, String right) {
		return MessageDigestHolder.equals(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
	}

	private static IllegalArgumentException invalidState() {
		return new IllegalArgumentException("Invalid OAuth state");
	}

	private static final class MessageDigestHolder {

		private MessageDigestHolder() {
		}

		private static boolean equals(byte[] left, byte[] right) {
			return java.security.MessageDigest.isEqual(left, right);
		}
	}
}
