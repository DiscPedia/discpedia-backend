package com.discpedia.service.ai;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.service.catalog.CatalogAlbum;
import com.discpedia.service.catalog.CatalogClient;
import com.discpedia.service.portfolio.CollectionValuationService;
import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
class AiAlbumVerifier {

	private static final int SEARCH_LIMIT = 10;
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
	private final Clock clock;
	private final int usedPriceMaxAgeDays;

	AiAlbumVerifier(CatalogClient catalog, MarketPriceSnapshotRepository prices, Clock clock,
			@Value("${app.ai.used-price-max-age-days:7}") int usedPriceMaxAgeDays) {
		if (usedPriceMaxAgeDays < 0) {
			throw new IllegalArgumentException("AI used price maximum age cannot be negative");
		}
		this.catalog = catalog;
		this.prices = prices;
		this.clock = clock;
		this.usedPriceMaxAgeDays = usedPriceMaxAgeDays;
	}

	List<AiVerifiedAlbum> verify(List<AiAlbumCandidate> candidates, AiSearchCriteria criteria, Set<Long> excluded) {
		LocalDate today = LocalDate.ofInstant(clock.instant(), CollectionValuationService.ZONE);
		var result = new LinkedHashMap<Long, AiVerifiedAlbum>();
		var searched = new HashSet<List<String>>();
		boolean catalogFailed = false;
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
			match(items, candidate, criteria, excluded, today).ifPresent(album -> result.putIfAbsent(album.albumId(), album));
			if (result.size() == AiModelOutput.MAX_ITEMS) {
				break;
			}
		}
		if (result.isEmpty() && catalogFailed) {
			throw new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_CATALOG_UNAVAILABLE", "Album catalog is unavailable");
		}
		return List.copyOf(result.values());
	}

	private Optional<AiVerifiedAlbum> match(List<CatalogAlbum> items, AiAlbumCandidate candidate,
			AiSearchCriteria criteria, Set<Long> excluded, LocalDate today) {
		var matches = new ArrayList<AiVerifiedAlbum>();
		var seen = new HashSet<Long>();
		for (CatalogAlbum album : items) {
			if (excluded.contains(album.id()) || !seen.add(album.id()) || !matchesAlbum(album, candidate, criteria)) {
				continue;
			}
			var price = usedPrice(album.id(), today);
			Integer salePrice = album.salePrice() > 0 ? album.salePrice() : null;
			boolean usedOnly = Boolean.TRUE.equals(criteria.usedOnly());
			Integer priceToCompare = usedOnly ? price.map(MarketPriceSnapshotEntity::getRepresentativePrice).orElse(null)
					: salePrice;
			if ((usedOnly && priceToCompare == null)
					|| (criteria.maxPrice() != null && (priceToCompare == null || priceToCompare > criteria.maxPrice()))) {
				continue;
			}
			matches.add(new AiVerifiedAlbum(album.id(), album.title(), album.artist(), album.coverUrl(), album.mediaType(),
					salePrice, price.map(MarketPriceSnapshotEntity::getRepresentativePrice).orElse(null),
					price.map(MarketPriceSnapshotEntity::getSnapshotDate).orElse(null), safeReason(candidate.reason())));
			if (matches.size() > 1) {
				return Optional.empty();
			}
		}
		return matches.stream().findFirst();
	}

	private static boolean matchesAlbum(CatalogAlbum album, AiAlbumCandidate candidate, AiSearchCriteria criteria) {
		String title = titleKey(candidate.title());
		String artist = artistKey(candidate.artist());
		return album.id() > 0 && album.mediaType() != null && album.mediaType() != MediaType.ETC
				&& !Boolean.TRUE.equals(album.adult())
				&& !title.isEmpty() && (title.equals(titleKey(album.title())) || title.equals(catalogTitleKey(album)))
				&& !artist.isEmpty() && artist.equals(artistKey(album.artist()))
				&& (criteria.mediaType() == null || album.mediaType() == criteria.mediaType())
				&& matchesGenre(album, criteria.genre())
				&& matchesRegion(album.categoryName(), criteria.region())
				&& (Boolean.TRUE.equals(criteria.usedOnly()) || available(album.stockStatus()));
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
}
