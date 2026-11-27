package com.discpedia.service.ai;

import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.V1AiDtos.ChatResponse;
import com.discpedia.dto.v1.V1AiDtos.RecommendationCard;
import com.discpedia.entity.MarketPriceSnapshotEntity;
import com.discpedia.repository.CollectionItemRepository;
import com.discpedia.service.catalog.CatalogAlbum;
import com.discpedia.service.catalog.CatalogClient;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
@RequiredArgsConstructor
class AiConversationActions {

	private static final Pattern WISHLIST_REQUEST = Pattern.compile(
			"(?iu)(?:(?:위시리스트|wishlist).*(?:담아|저장해|추가해|등록해|넣어)|찜해)"
					+ "(?:줘|주세요|줄래|줄수있어)[.!?]*$");
	private static final Pattern UNSPECIFIED_WISHLIST_REQUEST = Pattern.compile(
			"(?iu)(?:이거|그거|이음반|그음반|이앨범|그앨범)?(?:를|을)?"
					+ "(?:(?:위시리스트|wishlist)(?:에|로)?(?:담아|저장해|추가해|등록해|넣어)|찜해)"
					+ "(?:줘|주세요|줄래|줄수있어)[.!?]*$");
	private static final Pattern NEGATIVE_REQUEST = Pattern.compile(
			"저장하지|담지|추가하지|등록하지|넣지|하지마|말아|삭제|제거|빼줘|취소");
	private static final Pattern TURN_IN_TEXT = Pattern.compile("([1-9][0-9]{0,8})\\s*(?:번째|번)\\s*(?:대화|답변|턴)");
	private static final Pattern CARD_IN_TEXT = Pattern.compile("(첫|두|세|네|다섯|[1-5])\\s*(?:번째|번)");
	private static final Pattern MEDIA_IN_TEXT = Pattern.compile("(?i)(?<![a-z])(LP|CD)(?![a-z])");

	private final AiConversationStore store;
	private final AiAlbumVerifier verifier;
	private final CollectionItemRepository collections;
	private final CatalogClient catalog;

	Reply answer(long userId, UUID roomId, int lastTurn, String text, AiSearchCriteria previous, JsonNode reference) {
		var operation = AiModelOutput.enumValue(Operation.class, reference.path("operation"));
		var target = target(reference);
		if (operation == Operation.SAVE_WISHLIST) {
			var normalized = AiConversationStore.searchKey(text.strip()).replaceAll("\\s+", "");
			if (!WISHLIST_REQUEST.matcher(normalized).find() || NEGATIVE_REQUEST.matcher(normalized).find()) {
				return new Reply(message("음반을 저장하려면 위시리스트에 담아 달라고 말해 주세요.", previous, List.of()));
			}
			target = wishlistTarget(text, normalized, target);
			if (target == null) {
				return new Reply(message("저장할 음반의 제목이나 카드 번호를 알려주세요.", previous, List.of()));
			}
		}

		var cards = store.previousCards(userId, roomId, lastTurn, target);
		if (cards.isEmpty()) {
			return new Reply(message("대화에서 음반을 찾지 못했어요. 제목이나 아티스트를 알려주세요.", previous, List.of()));
		}
		var wishlist = collections.findAlbumIdsByUserIdAndStatus(userId, CollectionStatus.WISHLIST);
		var displayed = cards.stream().map(card -> copyCard(card, wishlist.contains(card.albumId()), card.usedPrice(),
				card.usedPriceObservedDate())).toList();
		if (operation != Operation.COMPARE_USED && displayed.size() > 1) {
			return new Reply(message("여러 음반을 찾았어요. 제목이나 판본을 골라 주세요.", previous, displayed));
		}

		var card = displayed.get(0);
		return switch (operation) {
			case RECALL -> new Reply(message("이전에 추천했던 음반이에요. 가격은 그때 확인한 값입니다.",
					previous, displayed));
			case USED_PRICE -> new Reply(usedPrice(previous, card));
			case SAVE_WISHLIST -> saveWishlist(previous, card);
			case COMPARE_USED -> new Reply(compareUsed(previous, displayed));
		};
	}

	private Reply saveWishlist(AiSearchCriteria criteria, RecommendationCard card) {
		if (card.wishlisted()) {
			return new Reply(message("이미 위시리스트에 있어요.", criteria, List.of(card)));
		}
		var album = catalog.findCollectionAlbum(card.albumId())
				.filter(item -> item.id() == card.albumId() && item.mediaType() == card.mediaType()
						&& !Boolean.TRUE.equals(item.adult()))
				.orElse(null);
		if (album == null) {
			return new Reply(message("현재 카탈로그에서 이 판본을 확인할 수 없어요.", criteria, List.of(card)));
		}
		var saved = copyCard(card, true, card.usedPrice(), card.usedPriceObservedDate());
		return new Reply(message("위시리스트에 담았어요.", criteria, List.of(saved)), album);
	}

	private ChatResponse usedPrice(AiSearchCriteria criteria, RecommendationCard card) {
		var offer = withRecentUsedPrice(card);
		String reply = offer.usedPrice() == null ? "최근 확인된 중고가가 없어요." : "최근 확인된 중고가를 보여드릴게요.";
		return message(reply, criteria, List.of(offer));
	}

	private ChatResponse compareUsed(AiSearchCriteria criteria, List<RecommendationCard> cards) {
		var priced = cards.stream().map(this::withRecentUsedPrice).filter(card -> card.usedPrice() != null)
				.sorted(Comparator.comparing(RecommendationCard::usedPrice).thenComparingLong(RecommendationCard::albumId))
				.toList();
		String reply = switch (priced.size()) {
			case 0 -> "선택한 음반의 최근 중고가가 없어요.";
			case 1 -> "최근 중고가가 확인된 음반은 한 장이에요.";
			default -> "최근 중고가가 확인된 음반을 저렴한 순서로 정리했어요.";
		};
		return message(reply, criteria, priced);
	}

	private RecommendationCard withRecentUsedPrice(RecommendationCard card) {
		var observed = verifier.recentUsedPrice(card.albumId());
		return copyCard(card, card.wishlisted(), observed.map(MarketPriceSnapshotEntity::getRepresentativePrice).orElse(null),
				observed.map(MarketPriceSnapshotEntity::getSnapshotDate).orElse(null));
	}

	private static Target target(JsonNode reference) {
		var query = reference.path("query");
		var media = reference.path("mediaType");
		return new Target(optionalNumber(reference, "turnNumber"), optionalNumber(reference, "cardPosition"),
				query.isMissingNode() || query.isNull() ? null : AiModelOutput.text(query, 120),
				media.isMissingNode() || media.isNull() ? null : AiModelOutput.enumValue(MediaType.class, media));
	}

	private static Target wishlistTarget(String text, String normalized, Target modelTarget) {
		var turnMatch = TURN_IN_TEXT.matcher(text);
		Integer turn = turnMatch.find() ? Integer.valueOf(turnMatch.group(1)) : null;
		var positionMatch = CARD_IN_TEXT.matcher(turnMatch.replaceAll(""));
		Integer position = positionMatch.find() ? cardPosition(positionMatch.group(1)) : null;
		String term = modelTarget.query();
		if (term != null && !normalized.contains(AiConversationStore.searchKey(term))) {
			term = null;
		}
		if (turn == null && position == null && term == null && !UNSPECIFIED_WISHLIST_REQUEST.matcher(normalized).matches()) {
			return null;
		}
		return new Target(turn, position, term, explicitMedia(text));
	}

	private static MediaType explicitMedia(String text) {
		var matcher = MEDIA_IN_TEXT.matcher(text);
		return matcher.find() ? MediaType.valueOf(matcher.group(1).toUpperCase(Locale.ROOT)) : null;
	}

	private static int cardPosition(String token) {
		return switch (token) {
			case "첫" -> 1;
			case "두" -> 2;
			case "세" -> 3;
			case "네" -> 4;
			case "다섯" -> 5;
			default -> Integer.parseInt(token);
		};
	}

	private static Integer optionalNumber(JsonNode reference, String field) {
		var value = reference.path(field);
		return value.isMissingNode() || value.isNull() ? null : AiModelOutput.positiveInt(value);
	}

	private static ChatResponse message(String reply, AiSearchCriteria criteria, List<RecommendationCard> cards) {
		return new ChatResponse(reply, criteria, cards, List.of());
	}

	private static RecommendationCard copyCard(RecommendationCard card, boolean wishlisted, Integer usedPrice,
			LocalDate observedDate) {
		return new RecommendationCard(card.albumId(), card.title(), card.artistName(), card.coverImageUrl(),
				card.mediaType(), card.salePrice(), usedPrice, observedDate, card.reason(), wishlisted);
	}

	private enum Operation {
		RECALL, USED_PRICE, COMPARE_USED, SAVE_WISHLIST
	}

	record Target(Integer turnNumber, Integer cardPosition, String query, MediaType mediaType) {
	}

	record Reply(ChatResponse response, CatalogAlbum wishlistAlbum) {

		Reply(ChatResponse response) {
			this(response, null);
		}
	}
}
