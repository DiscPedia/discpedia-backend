package com.discpedia.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class KopisConnectionCheckTests {

	@Test
	void parsesPerformanceAndPosterFromListAndDetail() {
		String xml = """
				<dbs><db><mt20id>PF123456</mt20id><prfnm>서울 공연</prfnm>
				<fcltynm>올림픽홀</fcltynm><poster>https://kopis.or.kr/poster.jpg</poster>
				<dtguidance>토요일(19:00)</dtguidance></db></dbs>
				""";

		var item = KopisConnectionCheck.parseList(xml).get(0);
		assertThat(item.id()).isEqualTo("PF123456");
		assertThat(item.poster()).isEqualTo("https://kopis.or.kr/poster.jpg");
		assertThat(KopisConnectionCheck.parseDetail(xml).schedule()).isEqualTo("토요일(19:00)");
	}

	@Test
	void recognizesKopisErrorEvenWhenHttpStatusWouldBeOk() {
		String xml = "<dbs><db><returncode>02</returncode><errmsg>INVALID KEY</errmsg></db></dbs>";
		assertThatThrownBy(() -> KopisConnectionCheck.parseList(xml))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("code 02");
	}

	@Test
	void treatsNoDataAsEmptyList() {
		String xml = "<dbs><db><returncode>04</returncode><errmsg>NODATA ERROR</errmsg></db></dbs>";
		assertThat(KopisConnectionCheck.parseList(xml)).isEmpty();
	}

	@Test
	void rejectsSearchRangesLongerThanThirtyOneDays() {
		LocalDate start = LocalDate.of(2026, 11, 30);
		assertThatThrownBy(() -> KopisConnectionCheck.validateRange(start, start.plusDays(31)))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
