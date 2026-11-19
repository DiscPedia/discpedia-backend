package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "push_devices", uniqueConstraints = {
		@UniqueConstraint(name = "uk_push_devices_user_installation", columnNames = {"user_id", "installation_id"}),
		@UniqueConstraint(name = "uk_push_devices_token_hash", columnNames = "token_hash")})
public class PushDeviceEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, updatable = false)
	private UserEntity user;

	@Column(name = "installation_id", length = 36, nullable = false, updatable = false)
	private String installationId;

	@Column(length = 2048)
	private String token;

	@Column(name = "token_hash", length = 64)
	private String tokenHash;

	@Column(name = "app_version", length = 80)
	private String appVersion;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	private PushDeviceEntity(UserEntity user, UUID installationId) {
		this.user = user;
		this.installationId = installationId.toString();
	}

	public static PushDeviceEntity forInstallation(UserEntity user, UUID installationId) {
		return new PushDeviceEntity(user, installationId);
	}

	public void register(String token, String tokenHash, String appVersion, Instant now) {
		this.token = token;
		this.tokenHash = tokenHash;
		this.appVersion = appVersion;
		this.updatedAt = now;
	}

	public boolean isActive() {
		return tokenHash != null;
	}

	public void deactivate(Instant now) {
		if (isActive()) {
			token = null;
			tokenHash = null;
			updatedAt = now;
		}
	}
}
