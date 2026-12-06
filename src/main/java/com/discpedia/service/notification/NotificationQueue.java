package com.discpedia.service.notification;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.P2ApiEnums.NotificationType;
import com.discpedia.entity.NotificationEntity;
import com.discpedia.entity.ObservedNewReleaseEntity;
import com.discpedia.entity.ReviewEntity;
import com.discpedia.entity.UserEntity;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.repository.NotificationRepository;
import com.discpedia.repository.NotificationSettingsRepository;
import com.discpedia.repository.ObservedNewReleaseRepository;
import com.discpedia.repository.UserFavoriteArtistRepository;
import com.discpedia.repository.UserRepository;
import com.discpedia.service.catalog.CatalogAlbum;
import java.text.Normalizer;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationQueue {

	private static final Pattern SPACE = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
	private static final Pattern ARTIST_ALIAS = Pattern.compile("^([^()]+)\\(([^()]+)\\)$");

	private final NotificationRepository notifications;
	private final NotificationSettingsRepository settings;
	private final ObservedNewReleaseRepository observedReleases;
	private final UserFavoriteArtistRepository favoriteArtists;
	private final CollectionItemRepository collections;
	private final UserRepository users;
	private final PushOutbox pushOutbox;
	private final Clock clock;

	@Transactional
	public void publishReviewLike(ReviewEntity review, UserEntity actor) {
		long ownerId = review.getUser().getId();
		if (actor.getId() == ownerId || !settings.findById(ownerId)
				.map(value -> value.allows(NotificationType.REVIEW_LIKE)).orElse(true)) {
			return;
		}
		var now = clock.instant();
		var notification = notifications.save(NotificationEntity.forReviewLike(review, actor, now));
		pushOutbox.enqueue(List.of(notification), now);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public int captureNewReleases(Collection<CatalogAlbum> albums, Instant scheduledAt) {
		if (albums.isEmpty()) {
			return 0;
		}
		boolean baseline = observedReleases.count() == 0;
		Set<Long> observed = observedReleases.findAllById(albums.stream().map(CatalogAlbum::id).toList()).stream()
				.map(ObservedNewReleaseEntity::getAlbumId).collect(Collectors.toSet());
		var discoveries = albums.stream().filter(album -> !observed.contains(album.id())).toList();
		observedReleases.saveAll(discoveries.stream().map(CatalogAlbum::id).sorted()
				.map(ObservedNewReleaseEntity::observe).toList());
		return baseline ? 0 : enqueue(NotificationType.ARTIST_NEW_RELEASE, discoveries, Map.of(), scheduledAt);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public int capturePreorders(Collection<CatalogAlbum> albums, Instant scheduledAt) {
		if (albums.isEmpty()) {
			return 0;
		}
		var albumIds = albums.stream().map(CatalogAlbum::id).toList();
		Map<Long, Set<Long>> wishlistSubscribers = new HashMap<>();
		for (var subscription : collections.findAlbumSubscriptions(CollectionStatus.WISHLIST, albumIds)) {
			wishlistSubscribers.computeIfAbsent(subscription.getAlbumId(), key -> new HashSet<>())
					.add(subscription.getUserId());
		}
		return enqueue(NotificationType.PREORDER_REMINDER, albums, wishlistSubscribers, scheduledAt);
	}

	@Transactional
	public int publishDue(Instant now) {
		var due = notifications.findDueForPublication(now);
		due.forEach(notification -> notification.publish(now));
		pushOutbox.enqueue(due, now);
		return due.size();
	}

	private int enqueue(NotificationType type, Collection<CatalogAlbum> albums, Map<Long, Set<Long>> wishlistSubscribers,
			Instant scheduledAt) {
		if (albums.isEmpty()) {
			return 0;
		}
		Map<String, Set<Long>> artistSubscribers = artistSubscribers();
		Map<Long, List<CatalogAlbum>> byUser = new TreeMap<>();
		for (CatalogAlbum album : albums) {
			var recipients = new HashSet<>(wishlistSubscribers.getOrDefault(album.id(), Set.of()));
			for (String name : artistKeys(album.artist())) {
				recipients.addAll(artistSubscribers.getOrDefault(name, Set.of()));
			}
			for (long userId : recipients) {
				byUser.computeIfAbsent(userId, key -> new ArrayList<>()).add(album);
			}
		}
		int queued = 0;
		for (var entry : byUser.entrySet()) {
			long userId = entry.getKey();
			var user = users.findLockedById(userId);
			if (user.isPresent() && settings.findById(userId).map(value -> value.allows(type)).orElse(true)) {
				queued += enqueueForUser(user.get(), type, entry.getValue(), scheduledAt);
			}
		}
		return queued;
	}

	private int enqueueForUser(UserEntity user, NotificationType type, List<CatalogAlbum> albums, Instant scheduledAt) {
		var albumIds = albums.stream().map(CatalogAlbum::id).toList();
		var existing = new HashSet<>(notifications.findScheduledAlbumIds(user.getId(), type, albumIds));
		var pending = albums.stream().filter(album -> existing.add(album.id()))
				.map(album -> notification(user, type, album, scheduledAt)).toList();
		return notifications.saveAll(pending).size();
	}

	private Map<String, Set<Long>> artistSubscribers() {
		Map<String, Set<Long>> subscribers = new HashMap<>();
		for (var subscription : favoriteArtists.findSubscriptions()) {
			indexArtist(subscribers, subscription.getName(), subscription.getUserId());
			indexArtist(subscribers, subscription.getDisplayName(), subscription.getUserId());
		}
		return subscribers;
	}

	private static void indexArtist(Map<String, Set<Long>> subscribers, String credit, long userId) {
		for (String name : artistKeys(credit)) {
			subscribers.computeIfAbsent(name, key -> new HashSet<>()).add(userId);
		}
	}

	private static List<String> artistKeys(String name) {
		String compact = SPACE.matcher(Normalizer.normalize(name, Normalizer.Form.NFKC)).replaceAll("")
				.toLowerCase(Locale.ROOT);
		if (compact.isEmpty()) {
			return List.of();
		}
		var alias = ARTIST_ALIAS.matcher(compact);
		return alias.matches() ? List.of(compact, alias.group(1), alias.group(2)) : List.of(compact);
	}

	private static NotificationEntity notification(UserEntity user, NotificationType type, CatalogAlbum album,
			Instant scheduledAt) {
		boolean preorder = type == NotificationType.PREORDER_REMINDER;
		String title = preorder ? "예약판매가 확인된 음반이 있어요" : "관심 아티스트의 신보가 등록됐어요";
		String albumTitle = album.title();
		if (albumTitle.codePointCount(0, albumTitle.length()) > 450) {
			albumTitle = albumTitle.substring(0, albumTitle.offsetByCodePoints(0, 450)) + "…";
		}
		String body = "「" + albumTitle + "」" + (preorder ? " 예약판매를 확인해 보세요." : " 신보를 확인해 보세요.");
		String imageUrl = album.coverUrl();
		if (imageUrl != null && imageUrl.length() > 1000) {
			imageUrl = null;
		}
		return NotificationEntity.schedule(user, type, album.id(), title, body, imageUrl, scheduledAt);
	}
}
