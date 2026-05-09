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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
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

	@Column(nullable = false, length = 100)
	private String nickname;

	@Column(length = 500)
	private String bio;

	@Column(name = "profile_image_url", length = 500)
	private String profileImageUrl;

	@Column(name = "onboarding_completed", nullable = false)
	private boolean onboardingCompleted;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	private UserEntity(String provider, String providerId, String email, String name, String pictureUrl) {
		this.provider = provider;
		this.providerId = providerId;
		this.email = email;
		this.name = name;
		this.pictureUrl = pictureUrl;
		this.nickname = name == null || name.isBlank() ? provider + "_" + providerId : name;
		this.profileImageUrl = pictureUrl;
		this.onboardingCompleted = false;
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

	public void updateClientProfile(String nickname, String bio, String profileImageUrl) {
		boolean changed = false;
		if (nickname != null && !Objects.equals(this.nickname, nickname)) {
			this.nickname = nickname;
			changed = true;
		}
		if (bio != null && !Objects.equals(this.bio, bio)) {
			this.bio = bio;
			changed = true;
		}
		if (profileImageUrl != null && !Objects.equals(this.profileImageUrl, profileImageUrl)) {
			this.profileImageUrl = profileImageUrl;
			changed = true;
		}
		if (changed) {
			this.updatedAt = Instant.now();
		}
	}

	public void completeOnboarding() {
		if (!onboardingCompleted) {
			this.onboardingCompleted = true;
			this.updatedAt = Instant.now();
		}
	}
}
