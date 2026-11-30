package com.discpedia.config;

import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/** 수동으로 실행하는 KOPIS 연결 점검. 애플리케이션 API와 DB에는 영향을 주지 않는다. */
public final class KopisConnectionCheck {

	private static final String ENDPOINT = "https://kopis.or.kr/openApi/restful/pblprfr";
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;
	private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

	private KopisConnectionCheck() {
	}

	public static void main(String[] args) {
		String key = System.getenv("KOPIS_API_KEY");
		if (key == null || key.isBlank()) {
			throw new IllegalStateException("Set KOPIS_API_KEY in the local .env before running this check.");
		}

		LocalDate start = date("KOPIS_CHECK_START_DATE", LocalDate.now(KOREA));
		LocalDate end = date("KOPIS_CHECK_END_DATE", start.plusDays(30));
		validateRange(start, end);

		HttpClient client = HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(8))
				.followRedirects(HttpClient.Redirect.NEVER)
				.build();
		try {
			String query = "?service=" + encode(key.strip())
					+ "&stdate=" + DATE_FORMAT.format(start)
					+ "&eddate=" + DATE_FORMAT.format(end)
					+ "&cpage=1&rows=5&shcate=CCCD";
			List<Performance> performances = parseList(fetch(client, ENDPOINT + query, "list"));
			System.out.printf("KOPIS popular-music list: %d performances (%s to %s).%n",
					performances.size(), start, end);
			if (performances.isEmpty()) {
				System.out.println("The API responded, but this date range returned no performances. Try another 31-day range.");
				return;
			}

			for (Performance performance : performances) {
				System.out.printf("- %s | %s | %s | poster: %s%n",
						performance.id(), performance.name(), performance.venue(), performance.poster());
			}
			Performance first = performances.get(0);
			Performance detail = parseDetail(fetch(client,
					ENDPOINT + "/" + encode(first.id()) + "?service=" + encode(key.strip()), "detail"));
			if (!first.id().equals(detail.id())) {
				throw new IllegalStateException("KOPIS detail ID did not match the list response.");
			}
			System.out.printf("KOPIS detail: %s | %s | %s | poster: %s | schedule: %s%n",
					detail.id(), detail.name(), detail.venue(), detail.poster(), detail.schedule());
		}
		catch (IOException ex) {
			throw new IllegalStateException("Could not reach KOPIS over HTTPS.");
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("KOPIS request was interrupted.");
		}
	}

	private static LocalDate date(String name, LocalDate fallback) {
		String value = System.getenv(name);
		if (value == null || value.isBlank()) return fallback;
		try {
			return LocalDate.parse(value.strip(), DATE_FORMAT);
		}
		catch (DateTimeParseException ex) {
			throw new IllegalArgumentException(name + " must use yyyyMMdd.");
		}
	}

	static void validateRange(LocalDate start, LocalDate end) {
		long days = ChronoUnit.DAYS.between(start, end);
		if (days < 0 || days > 30) {
			throw new IllegalArgumentException("KOPIS search range must be 1 to 31 inclusive days.");
		}
	}

	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}

	private static String fetch(HttpClient client, String url, String stage) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(15))
				.header("Accept", "application/xml")
				.GET()
				.build();
		HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (response.statusCode() != 200) {
			throw new IllegalStateException("KOPIS " + stage + " returned HTTP " + response.statusCode() + ".");
		}
		return response.body();
	}

	static List<Performance> parseList(String xml) {
		NodeList nodes = document(xml).getElementsByTagName("db");
		List<Performance> performances = new ArrayList<>();
		for (int index = 0; index < nodes.getLength(); index++) {
			Element db = (Element) nodes.item(index);
			if (noData(db)) return List.of();
			checkError(db);
			performances.add(performance(db));
		}
		return performances;
	}

	static Performance parseDetail(String xml) {
		NodeList nodes = document(xml).getElementsByTagName("db");
		if (nodes.getLength() == 0) throw new IllegalStateException("KOPIS detail response contained no performance.");
		Element db = (Element) nodes.item(0);
		checkError(db);
		return performance(db);
	}

	private static boolean noData(Element db) {
		return "04".equals(text(db, "returncode"));
	}

	private static void checkError(Element db) {
		String code = text(db, "returncode");
		if (!code.isEmpty() && !"00".equals(code)) {
			throw new IllegalStateException("KOPIS rejected the request (code " + code + ").");
		}
	}

	private static Performance performance(Element db) {
		String id = text(db, "mt20id");
		if (id.isEmpty()) throw new IllegalStateException("KOPIS response omitted a performance ID.");
		return new Performance(id, text(db, "prfnm"), text(db, "fcltynm"),
				text(db, "poster"), text(db, "dtguidance"));
	}

	private static org.w3c.dom.Document document(String xml) {
		try {
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
			factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
			factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
			factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
			factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
			factory.setXIncludeAware(false);
			factory.setExpandEntityReferences(false);
			factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
			factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
			return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
		}
		catch (ParserConfigurationException | SAXException | IOException ex) {
			throw new IllegalStateException("KOPIS returned invalid XML.");
		}
	}

	private static String text(Element db, String tag) {
		NodeList nodes = db.getElementsByTagName(tag);
		return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().strip();
	}

	record Performance(String id, String name, String venue, String poster, String schedule) {
	}
}
