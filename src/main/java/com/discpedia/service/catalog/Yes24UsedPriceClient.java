package com.discpedia.service.catalog;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(name = "app.catalog.provider", havingValue = "yes24", matchIfMissing = true)
class Yes24UsedPriceClient {

	private static final String BASE_URL = "https://www.yes24.com";
	private static final String USED_HUB_PATH = "/Product/UsedShopHub/Hub/";
	private static final int MAX_HTML_BYTES = 2 * 1024 * 1024;
	private static final Pattern COUNT = Pattern.compile("중고상품\\s*\\(([0-9,]+)\\s*개\\)");
	private static final Pattern PRICE = Pattern.compile("([0-9,]+)\\s*원\\s*~?");

	private final RestClient client;

	Yes24UsedPriceClient(@Qualifier("yes24ProductRestClient") RestClient client) {
		this.client = client;
	}

	Optional<Quote> find(long albumId) {
		if (!CatalogAlbumId.isYes24(albumId)) {
			return Optional.empty();
		}
		long productId = CatalogAlbumId.toYes24(albumId);
		return client.get().uri("/product/goods/{productId}", productId).accept(MediaType.TEXT_HTML)
				.exchange((request, response) -> {
					if (!response.getStatusCode().is2xxSuccessful()) {
						throw new IllegalStateException("YES24 product page is unavailable");
					}
					byte[] html = response.getBody().readNBytes(MAX_HTML_BYTES + 1);
					if (html.length > MAX_HTML_BYTES) {
						throw new IllegalStateException("YES24 product page exceeds the response limit");
					}
					var type = response.getHeaders().getContentType();
					var charset = type == null || type.getCharset() == null ? StandardCharsets.UTF_8 : type.getCharset();
					return parse(new String(html, charset), productId);
				});
	}

	static Optional<Quote> parse(String html, long productId) {
		String hubPath = USED_HUB_PATH + productId;
		for (var anchor : Jsoup.parse(html, BASE_URL).select("a[href*=/Product/UsedShopHub/Hub/]")) {
			if (!(BASE_URL + hubPath).equals(anchor.absUrl("href"))) {
				continue;
			}
			var count = COUNT.matcher(anchor.ownText());
			if (!count.find()) {
				continue;
			}
			int listings = parseWon(count.group(1));
			if (listings == 0) {
				return Optional.of(new Quote(null, 0));
			}
			var amount = anchor.selectFirst("em.txC_blue");
			if (amount == null) {
				continue;
			}
			var price = PRICE.matcher(amount.text());
			if (price.matches()) {
				int won = parseWon(price.group(1));
				if (won > 0) {
					return Optional.of(new Quote(won, listings));
				}
			}
		}
		return Optional.empty();
	}

	private static int parseWon(String value) {
		if (!value.matches("[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+")) {
			throw new IllegalArgumentException("Invalid YES24 market number");
		}
		return Integer.parseInt(value.replace(",", ""));
	}

	record Quote(Integer price, int listingCount) {
	}
}
