package com.discpedia.service.ai;

import static com.discpedia.dto.v1.ApiEnums.MediaType.CD;
import static com.discpedia.dto.v1.ApiEnums.MediaType.LP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.exception.V1ApiException;
import com.discpedia.repository.MarketPriceSnapshotRepository;
import com.discpedia.service.catalog.CatalogAlbum;
import com.discpedia.service.catalog.CatalogClient;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class AiAlbumVerifierTests {

	private static final Instant NOW = Instant.parse("2026-11-26T16:00:00Z");
	private static final LocalDate TODAY = LocalDate.of(2026, 11, 27);

	@Mock
	private CatalogClient catalog;

	@Mock
	private MarketPriceSnapshotRepository prices;

	@Mock
	private AiModelClient model;

	@Test
	void keepsModelOrderAfterVerifyingArtistFormatBudgetAndDuplicates() {
		search("비적응 새소년", album(1, "비적응", "다른 가수", LP, 39000),
				album(2, "비적응", "새소년", CD, 29000), album(3, "비적응 [LP]", "새소년 (SE SO NEON)", LP, 46500));
		search("없는음반 새소년", album(4, "다른 음반", "새소년", LP, 30000));
		search("Team Baby 검정치마", album(5, "TEAM BABY", "검정치마", LP, 58000));
		search("C 카더가든", album(7, "C [LP]", "카더가든", LP, 41000));
		modelMatches("""
				{"matches":[]}
				""");

		var items = verifier().verify(List.of(candidate("비적응", "새소년"), candidate("없는음반", "새소년"),
				candidate("Team Baby", "검정치마"), candidate("C", "카더가든"), candidate("비적응", "새소년")),
				new AiSearchCriteria(LP, 50000, null, null, null, null), Set.of());

		assertThat(items).extracting(AiVerifiedAlbum::albumId).containsExactly(3L, 7L);
		verify(catalog).search(eq("비적응 새소년"), anyInt(), eq(0));
	}

	@Test
	void usesOnlyRecentObservedUsedPricesWithinBudget() {
		search("First Artist", album(1, "First", "Artist", LP, 70000));
		search("Second Artist", album(2, "Second", "Artist", LP, 10000));
		search("Third Artist", album(3, "Third", "Artist", LP, 10000));
		price(1, TODAY.minusDays(1), 39000);
		price(2, TODAY.minusDays(8), 30000);
		price(3, TODAY, 51000);

		var items = verifier().verify(List.of(candidate("First", "Artist"), candidate("Second", "Artist"),
						candidate("Third", "Artist")),
				new AiSearchCriteria(LP, 50000, true, null, null, null), Set.of());

		assertThat(items).singleElement().satisfies(item -> {
			assertThat(item.albumId()).isEqualTo(1L);
			assertThat(item.usedPrice()).isEqualTo(39000);
			assertThat(item.usedPriceObservedDate()).isEqualTo(TODAY.minusDays(1));
		});
	}

	@Test
	void matchesYes24DecoratedTitlesAndTreatsBroadLpGenreAsUnknown() {
		search("TEAM BABY 검정치마", album(21, "검정치마 (The Black Skirts) 3집 - Part.1 [Team Baby]",
				"검정치마", CD, 16000));
		var cd = verifier().verify(List.of(candidate("TEAM BABY", "검정치마")),
				new AiSearchCriteria(CD, 50000, null, null, null, null), Set.of());
		assertThat(cd).extracting(AiVerifiedAlbum::albumId).containsExactly(21L);

		search("집 한로로", album(22, "한로로 (HANRORO) - 2nd LP '집' [2LP]", "한로로 (HANRORO)", LP,
				45000, "CD/LP-가요 LP"));
		var lp = verifier().verify(List.of(candidate("집", "한로로")),
				new AiSearchCriteria(LP, 50000, null,
						MusicGenre.INDIE_ROCK, AiSearchCriteria.Region.DOMESTIC, null),
				Set.of());
		assertThat(lp).extracting(AiVerifiedAlbum::albumId).containsExactly(22L);
		verifyNoInteractions(model);
	}

	@Test
	void usesOneModelCallForDecoratedTitlesMissingArtistsAndWrongAlbums() {
		search("201 검정치마", album(31, "검정치마 1집 - 201 [Special Edition][재발매]", "검정치마", CD, 17800));
		search("가장 보통의 존재 언니네이발관",
				album(32, "언니네 이발관 5집 - 가장 보통의 존재", "", CD, 14900));
		search("Rumours Fleetwood Mac", album(33, "Rumours Live", "Fleetwood Mac", CD, 13900));
		search("이상기후 쏜애플", album(34, "쏜애플 (Thornapple) 2집 - 이상기후", "", CD, 14900),
				album(35, "쏜애플 - 이상기후 [컬러 LP]", "", LP, 39900),
				album(36, "쏜애플 - 이상기후 [Special Edition]", "", CD, 60000),
				album(37, "[중고] 쏜애플 - 이상기후", "", CD, 10000, "중고음반>중고가요"),
				album(38, "쏜애플 - 이상기후 [Special Edition]", "쏜애플", CD, 12000, "가요>인디", true));
		modelMatches("""
				{"matches":[{"candidateIndex":3,"albumIds":[35,36,37,38,34]},
				 {"candidateIndex":0,"albumIds":[31]},
				 {"candidateIndex":1,"albumIds":[32]},
				 {"candidateIndex":2,"albumIds":[34,999]}]}
				""");

		var items = verifier().verify(List.of(candidate("201", "검정치마"),
				candidate("가장 보통의 존재", "언니네이발관"), candidate("Rumours", "Fleetwood Mac"),
				candidate("이상기후", "쏜애플")), new AiSearchCriteria(CD, 50000, null, null, null, null), Set.of());

		assertThat(items).extracting(AiVerifiedAlbum::albumId).containsExactly(31L, 32L, 34L);
		assertThat(items.get(1).artistName()).isEqualTo("언니네이발관");
		verify(model).generate(anyString(), any());
	}

	@Test
	void returnsExactMatchesWhenModelAdjudicationIsUnavailable() {
		search("First Artist", album(41, "First", "Artist", CD, 18000));
		search("Second Artist", album(42, "Artist - Second [Special Edition]", "Artist", CD, 20000));
		when(model.generate(anyString(), any())).thenThrow(new V1ApiException(
				HttpStatus.SERVICE_UNAVAILABLE, "AI_MODEL_UNAVAILABLE", "AI model is unavailable"));

		var items = verifier().verify(List.of(candidate("First", "Artist"), candidate("Second", "Artist")),
				AiSearchCriteria.EMPTY, Set.of());

		assertThat(items).extracting(AiVerifiedAlbum::albumId).containsExactly(41L);
	}

	@Test
	void choosesTheCheapestExactEditionWithinTheRequestedFormat() {
		search("First Artist", album(51, "First [CD]", "Artist", CD, 18000),
				album(52, "First", "Artist", CD, 16000), album(53, "First", "Artist", LP, 14000));

		var items = verifier().verify(List.of(candidate("First", "Artist")),
				new AiSearchCriteria(CD, 50000, null, null, null, null), Set.of());

		assertThat(items).extracting(AiVerifiedAlbum::albumId).containsExactly(52L);
		verifyNoInteractions(model);
	}

	@Test
	void distinguishesCatalogOutageFromEmptyResults() {
		when(catalog.search(eq("First Artist"), anyInt(), eq(0)))
				.thenThrow(new V1ApiException(HttpStatus.SERVICE_UNAVAILABLE, "CATALOG_UNAVAILABLE", "provider error"));

		assertThatThrownBy(() -> verifier().verify(List.of(candidate("First", "Artist")),
				AiSearchCriteria.EMPTY, Set.of()))
				.isInstanceOfSatisfying(V1ApiException.class,
						error -> assertThat(error.getErrorCode()).isEqualTo("AI_CATALOG_UNAVAILABLE"));
	}

	private AiAlbumVerifier verifier() {
		return new AiAlbumVerifier(catalog, prices, new AiAlbumIdentityMatcher(model), Clock.fixed(NOW, ZoneOffset.UTC), 7);
	}

	private void modelMatches(String json) {
		when(model.generate(anyString(), any())).thenReturn(new ObjectMapper().readTree(json));
	}

	private void search(String query, CatalogAlbum... albums) {
		when(catalog.search(eq(query), anyInt(), eq(0))).thenReturn(new CatalogClient.AlbumPage(List.of(albums), albums.length));
	}

	private void price(long id, LocalDate date, int price) {
		when(prices.findFirstByAladinItemIdAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(id, TODAY))
				.thenReturn(Optional.of(MarketPriceSnapshotEntity.create(id, date, price, 1, NOW)));
	}

	private static AiAlbumCandidate candidate(String title, String artist) {
		return new AiAlbumCandidate(title, artist, "추천 이유");
	}

	private static CatalogAlbum album(long id, String title, String artist, MediaType media, int price) {
		return album(id, title, artist, media, price, "가요>인디");
	}

	private static CatalogAlbum album(long id, String title, String artist, MediaType media, int price, String category) {
		return album(id, title, artist, media, price, category, false);
	}

	private static CatalogAlbum album(long id, String title, String artist, MediaType media, int price, String category,
			boolean adult) {
		return new CatalogAlbum(id, title, artist, media, null, "https://example.com/cover", null, null, null,
				category, price, price, null, null, null, "MUSIC", "판매중", 0, 0, adult, null, 0, null);
	}
}
