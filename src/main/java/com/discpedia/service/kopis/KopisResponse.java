package com.discpedia.service.kopis;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

final class KopisResponse {

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu.MM.dd")
			.withResolverStyle(ResolverStyle.STRICT);

	private KopisResponse() {
	}

	static List<KopisClient.Performance> parse(byte[] xml) {
		return items(xml).stream().map(KopisResponse::performance).toList();
	}

	static KopisClient.PerformanceDetail parseDetail(byte[] xml, String kopisId) {
		List<Element> items = items(xml);
		if (items.isEmpty()) {
			return null;
		}
		if (items.size() != 1) {
			throw new IllegalArgumentException("KOPIS detail must contain a single performance");
		}
		Element item = items.get(0);
		KopisClient.Performance performance = performance(item);
		if (!kopisId.equals(performance.kopisId())) {
			throw new IllegalArgumentException("KOPIS detail ID does not match the request");
		}
		return new KopisClient.PerformanceDetail(performance, text(item, "prfcast"), text(item, "dtguidance"));
	}

	private static List<Element> items(byte[] xml) {
		try {
			var factory = DocumentBuilderFactory.newInstance();
			factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
			factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
			factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
			factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
			factory.setXIncludeAware(false);
			factory.setExpandEntityReferences(false);
			factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
			factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
			var builder = factory.newDocumentBuilder();
			builder.setErrorHandler(new DefaultHandler());
			Element root = builder.parse(new ByteArrayInputStream(xml)).getDocumentElement();
			if (!"dbs".equals(root.getTagName())) {
				throw new IllegalArgumentException("Invalid KOPIS response");
			}
			String code = text(root, "returncode");
			if ("04".equals(code)) {
				return List.of();
			}
			if (code != null && !"00".equals(code)) {
				throw new IllegalArgumentException("KOPIS rejected the request");
			}
			NodeList nodes = root.getElementsByTagName("db");
			List<Element> items = new ArrayList<>();
			for (int i = 0; i < nodes.getLength(); i++) {
				items.add((Element) nodes.item(i));
			}
			return items;
		}
		catch (ParserConfigurationException | SAXException | IOException ex) {
			throw new IllegalArgumentException("Invalid KOPIS XML");
		}
	}

	private static KopisClient.Performance performance(Element item) {
		String id = text(item, "mt20id");
		String name = text(item, "prfnm");
		if (id == null || name == null) {
			throw new IllegalArgumentException("KOPIS performance identity is missing");
		}
		return new KopisClient.Performance(id, name, date(item, "prfpdfrom"), date(item, "prfpdto"),
				text(item, "fcltynm"), text(item, "poster"));
	}

	private static LocalDate date(Element item, String field) {
		String value = text(item, field);
		return value == null ? null : LocalDate.parse(value, DATE);
	}

	private static String text(Element item, String field) {
		NodeList nodes = item.getElementsByTagName(field);
		if (nodes.getLength() == 0) {
			return null;
		}
		String value = nodes.item(0).getTextContent().strip();
		return value.isEmpty() ? null : value;
	}
}
