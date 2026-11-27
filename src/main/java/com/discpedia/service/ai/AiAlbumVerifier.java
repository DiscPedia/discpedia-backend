package com.discpedia.service.ai;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.service.ai.AiAlbumIdentityMatcher.Comparison;
import com.discpedia.service.ai.AiAlbumIdentityMatcher.Offer;
import com.discpedia.service.catalog.CatalogAlbum;
import com.discpedia.service.catalog.CatalogClient;
import com.discpedia.service.portfolio.CollectionValuationService;
import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Slf4j
@Component
class AiAlbumVerifier {

	private static final int SEARCH_LIMIT = 10;
	private static final int MAX_COMPARISON_OFFERS = 5;
	private static final Pattern TITLE_FORMAT = Pattern.compile(
			"(?iu)(?:\\s*[\\[(](?:[^\\])]*\\s)?(?:\\d*LP|\\d*CD|VINYL)[\\])]|\\s+(?:LP|CD|VINYL))$");
	private static final Pattern ARTIST_EDITION = Pattern.compile("\\s+(?:정규\\s*)?\\d+집$");
	private static final Pattern TITLE_EDITION = Pattern.compile(
			"(?iu)^(?:(?:(?:정규\\s*)?\\d+집|\\d+(?:st|nd|rd|th)\\s+(?:LP|CD|EP|album)|part\\.?\\s*\\d+)\\s*(?:[:-]\\s*)?)+");
	private static final Pattern ARTIST_SUFFIX = Pattern.compile("(?iu)(?:\\s*\\([^()]+\\)|\\s+(?:노래|연주))$");
	private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^\\p{L}\\p{N}]+");
	private static final Pattern COMMERCIAL_CLAIM = Pattern.compile(
			"(?iu)[₩$]|\\d[\\d, .]*\\s*(?:[만천백]\\s*)?원|품절|재입고|리프레스|재고|최저가|판매가|재발매|판매\\s*중|\\bKRW\\b");

	private final CatalogClient catalog;
	private final MarketPriceSnapshotRepository prices;
	private final AiAlbumIdentityMatcher identityMatcher;
	private final Clock clock;
	private final int usedPriceMaxAgeDays;

	AiAlbumVerifier(CatalogClient catalog, MarketPriceSnapshotRepository prices, AiAlbumIdentityMatcher identityMatcher,
			Clock clock,
			@Value("${app.ai.used-price-max-age-days:7}") int usedPriceMaxAgeDays) {
		if (usedPriceMaxAgeDays < 0) {
			throw new IllegalArgumentException("AI used price maximum age cannot be negative");
		}
		this.catalog = catalog;
		this.prices = prices;
		this.identityMatcher = identityMatcher;
		this.clock = clock;
		this.usedPriceMaxAgeDays = usedPriceMaxAgeDays;
	}

	List<AiVerifiedAlbum> verify(List<AiAlbumCandidate> candidates, AiSearchCriteria criteria, Set<Long> excluded) {
		LocalDate today = LocalDate.ofInstant(clock.instant(), CollectionValuationService.ZONE);
		var checks = new ArrayList<CandidateCheck>();
		var searched = new HashSet<List<String>>();
		var exactIds = new HashSet<Long>();
		boolean catalogFailed = false;
		boolean usedOnly = Boolean.TRUE.equals(criteria.usedOnly());
		for (AiAlbumCandidate candidate : candidates.stream().limit(AiModelOutput.MAX_CANDIDATES).toList()) {
			if (!searched.add(List.of(titleKey(candidate.title()), artistKey(candidate.artist())))) {
				continue;
			}
			List<CatalogAlbum> items;
			try {
				items = catalog.search(candidate.title() + " " + candidate.artist(), SEARCH_LIMIT, 0).items();
			}
			catch (V1ApiException ex) {
				if (ex.getStatus().is5xxServerError()) {
					catalogFailed = true;
					continue;
				}
				throw ex;
			}
			var offers = eligibleOffers(items, criteria, excluded, today);
			var exact = offers.stream().filter(offer -> exactMatch(offer.album(), candidate))
					.min(offerOrder(usedOnly));
			checks.add(new CandidateCheck(candidate, exact, offers.stream().limit(MAX_COMPARISON_OFFERS).toList()));
			exact.ifPresent(offer -> exactIds.add(offer.album().id()));
			if (exactIds.size() == AiModelOutput.MAX_ITEMS) {
				break;
			}
		}

		Map<Integer, Set<Long>> modelMatches = compareUnclearOffers(checks, !exactIds.isEmpty());
		var result = verifiedAlbums(checks, modelMatches, usedOnly, today);
		if (result.isEmpty() && catalogFailed) {
			throw new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_CATALOG_UNAVAILABLE", "Album catalog is unavailable");
		}
		return result;
	}

	private Map<Integer, Set<Long>> compareUnclearOffers(List<CandidateCheck> checks, boolean hasExactMatch) {
		var comparisons = new ArrayList<Comparison>();
		for (int index = 0; index < checks.size(); index++) {
			var check = checks.get(index);
			if (check.exact().isEmpty() && !check.offers().isEmpty()) {
				var candidate = check.candidate();
				var offers = check.offers().stream().map(EligibleOffer::album).map(Offer::of).toList();
				comparisons.add(new Comparison(index, candidate.title(), candidate.artist(), offers));
			}
		}
		if (comparisons.isEmpty()) {
			return Map.of();
		}
		try {
			return identityMatcher.match(comparisons);
		}
		catch (V1ApiException ex) {
			if (!hasExactMatch || !ex.getStatus().is5xxServerError()) {
				throw ex;
			}
			log.warn("ai_album_identity_match_failed code={}", ex.getErrorCode());
			return Map.of();
		}
	}

	private List<AiVerifiedAlbum> verifiedAlbums(List<CandidateCheck> checks, Map<Integer, Set<Long>> modelMatches,
			boolean usedOnly, LocalDate today) {
		var result = new LinkedHashMap<Long, AiVerifiedAlbum>();
		for (int index = 0; index < checks.size(); index++) {
			var check = checks.get(index);
			Set<Long> matchedIds = modelMatches.getOrDefault(index, Set.of());
			var offer = check.exact().or(() -> check.offers().stream()
					.filter(item -> matchedIds.contains(item.album().id()))
					.min(offerOrder(usedOnly)));
			if (offer.isPresent() && !result.containsKey(offer.get().album().id())) {
				var verified = toCard(offer.get(), check.candidate(), usedOnly, today);
				result.put(verified.albumId(), verified);
				if (result.size() == AiModelOutput.MAX_ITEMS) {
					break;
				}
			}
		}
		return List.copyOf(result.values());
	}

	private List<EligibleOffer> eligibleOffers(List<CatalogAlbum> items, AiSearchCriteria criteria,
			Set<Long> excluded, LocalDate today) {
		var offers = new ArrayList<EligibleOffer>();
		var seen = new HashSet<Long>();
		boolean usedOnly = Boolean.TRUE.equals(criteria.usedOnly());
		for (CatalogAlbum album : items) {
			if (excluded.contains(album.id()) || !seen.add(album.id()) || !meetsCatalogCriteria(album, criteria)) {
				continue;
			}
			var used = usedOnly ? usedPrice(album.id(), today).orElse(null) : null;
			Integer price = usedOnly
					? (used == null ? null : used.getRepresentativePrice())
					: salePrice(album);
			if ((usedOnly && price == null)
					|| (criteria.maxPrice() != null && (price == null || price > criteria.maxPrice()))) {
				continue;
			}
			offers.add(new EligibleOffer(album, used, price));
		}
		return offers;
	}

	private AiVerifiedAlbum toCard(EligibleOffer offer, AiAlbumCandidate candidate, boolean usedOnly, LocalDate today) {
		var album = offer.album();
		var used = usedOnly ? Optional.ofNullable(offer.used()) : usedPrice(album.id(), today);
		String artist = album.artist().isBlank() ? candidate.artist() : album.artist();
		return new AiVerifiedAlbum(album.id(), album.title(), artist, album.coverUrl(), album.mediaType(), salePrice(album),
				used.map(MarketPriceSnapshotEntity::getRepresentativePrice).orElse(null),
				used.map(MarketPriceSnapshotEntity::getSnapshotDate).orElse(null), safeReason(candidate.reason()));
	}

	private static Comparator<EligibleOffer> offerOrder(boolean usedOnly) {
		return Comparator.<EligibleOffer, Boolean>comparing(offer -> !usedOnly && !inStock(offer.album().stockStatus()))
				.thenComparing(EligibleOffer::price, Comparator.nullsLast(Integer::compareTo))
				.thenComparingLong(offer -> offer.album().id());
	}

	private static boolean inStock(String stockStatus) {
		return stockStatus != null && Set.of("판매중", "instock").contains(normalize(stockStatus));
	}

	private static Integer salePrice(CatalogAlbum album) {
		return album.salePrice() > 0 ? album.salePrice() : null;
	}

	private static boolean exactMatch(CatalogAlbum album, AiAlbumCandidate candidate) {
		String title = titleKey(candidate.title());
		String artist = artistKey(candidate.artist());
		return !title.isEmpty() && (title.equals(titleKey(album.title())) || title.equals(catalogTitleKey(album)))
				&& !artist.isEmpty() && artist.equals(artistKey(album.artist()));
	}

	private static boolean meetsCatalogCriteria(CatalogAlbum album, AiSearchCriteria criteria) {
		return album.id() > 0 && album.mediaType() != null && album.mediaType() != MediaType.ETC
				&& !Boolean.TRUE.equals(album.adult())
				&& !isUsedListing(album)
				&& (criteria.mediaType() == null || album.mediaType() == criteria.mediaType())
				&& matchesGenre(album, criteria.genre())
				&& matchesRegion(album.categoryName(), criteria.region())
				&& (Boolean.TRUE.equals(criteria.usedOnly()) || available(album.stockStatus()));
	}

	private static boolean isUsedListing(CatalogAlbum album) {
		return album.title().stripLeading().startsWith("[중고]")
				|| (album.categoryName() != null && album.categoryName().contains("중고음반"));
	}

	Optional<MarketPriceSnapshotEntity> recentUsedPrice(long albumId) {
		return usedPrice(albumId, LocalDate.ofInstant(clock.instant(), CollectionValuationService.ZONE));
	}

	private Optional<MarketPriceSnapshotEntity> usedPrice(long albumId, LocalDate today) {
		return prices.findFirstByAladinItemIdAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(albumId, today)
				.filter(price -> price.getRepresentativePrice() != null && price.getListingCount() > 0
						&& !price.getSnapshotDate().isBefore(today.minusDays(usedPriceMaxAgeDays)));
	}

	private static boolean matchesRegion(String category, AiSearchCriteria.Region region) {
		if (region == null) {
			return true;
		}
		if (category == null) {
			return false;
		}
		return switch (region) {
			case DOMESTIC -> category.contains("국내") || category.contains("가요");
			case INTERNATIONAL -> category.contains("해외") || category.contains("외국");
		};
	}

	private static boolean matchesGenre(CatalogAlbum album, MusicGenre requested) {
		if (requested == null) {
			return true;
		}
		MusicGenre category = MusicGenre.fromCategory(album.categoryId(), album.categoryName());
		// A general merchandise category such as "가요 LP" does not describe a musical genre.
		return category == MusicGenre.ETC || category == requested;
	}

	private static boolean available(String status) {
		String value = status == null ? "" : normalize(status);
		return !value.contains("품절") && !value.contains("절판") && !value.contains("판매중지")
				&& !value.contains("판매종료") && !value.contains("outofstock") && !value.contains("soldout");
	}

	private static String safeReason(String reason) {
		return COMMERCIAL_CLAIM.matcher(reason).find() ? "요청 조건에 맞는 음반이에요." : reason;
	}

	private static String titleKey(String value) {
		return normalize(TITLE_FORMAT.matcher(value.strip()).replaceFirst(""));
	}

	private static String catalogTitleKey(CatalogAlbum album) {
		String title = album.title();
		int delimiter = title.indexOf(" - ");
		if (delimiter < 0) {
			return titleKey(title);
		}
		String prefix = ARTIST_EDITION.matcher(title.substring(0, delimiter).strip()).replaceFirst("");
		if (!artistKey(prefix).equals(artistKey(album.artist()))) {
			return titleKey(title);
		}
		String withoutArtist = title.substring(delimiter + 3).strip();
		return titleKey(TITLE_EDITION.matcher(withoutArtist).replaceFirst(""));
	}

	private static String artistKey(String value) {
		return normalize(ARTIST_SUFFIX.matcher(value.strip()).replaceFirst(""));
	}

	private static String normalize(String value) {
		return NON_ALPHANUMERIC.matcher(Normalizer.normalize(value, Normalizer.Form.NFKC)
				.toLowerCase(Locale.ROOT)).replaceAll("");
	}

	private record CandidateCheck(AiAlbumCandidate candidate, Optional<EligibleOffer> exact, List<EligibleOffer> offers) {
	}

	private record EligibleOffer(CatalogAlbum album, MarketPriceSnapshotEntity used, Integer price) {
	}
}
