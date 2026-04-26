package com.discpedia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(
		name = "users",
		uniqueConstraints = @UniqueConstraint(
				name = "uk_users_provider_provider_id",
				columnNames = {"provider", "provider_id"}))
public class UserEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 30)
	private String provider;

	@Column(name = "provider_id", nullable = false, length = 191)
	private String providerId;

	@Column(length = 255)
	private String email;

	@Column(length = 100)
	private String name;

	@Column(name = "picture_url", length = 500)
	private String pictureUrl;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected UserEntity() {
	}

	private UserEntity(String provider, String providerId, String email, String name, String pictureUrl) {
		this.provider = provider;
		this.providerId = providerId;
		this.email = email;
		this.name = name;
		this.pictureUrl = pictureUrl;
		Instant now = Instant.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	public static UserEntity oauth(String provider, String providerId, String email, String name, String pictureUrl) {
		return new UserEntity(provider, providerId, email, name, pictureUrl);
	}

	public void updateProfile(String email, String name, String pictureUrl) {
		if (Objects.equals(this.email, email)
				&& Objects.equals(this.name, name)
				&& Objects.equals(this.pictureUrl, pictureUrl)) {
			return;
		}
		this.email = email;
		this.name = name;
		this.pictureUrl = pictureUrl;
		this.updatedAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public String getProvider() {
		return provider;
	}

	public String getProviderId() {
		return providerId;
	}

	public String getEmail() {
		return email;
	}

	public String getName() {
		return name;
	}

	public String getPictureUrl() {
		return pictureUrl;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
