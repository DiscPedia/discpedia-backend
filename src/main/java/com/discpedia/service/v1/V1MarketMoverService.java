package com.discpedia.service.v1;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.P2ApiEnums.MarketMoverDirection;
import com.discpedia.dto.v1.P2ApiEnums.MarketMoverPeriod;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1P2MarketDtos.MarketMoverAlbumResponse;
import com.discpedia.dto.v1.V1P2MarketDtos.MarketMoverResponse;
import com.discpedia.service.portfolio.CollectionValuationService;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class V1MarketMoverService {

	private static final String MOVERS = """
			with price_dates as (
				select aladin_item_id as album_id, min(snapshot_date) as first_date, max(snapshot_date) as last_date
				from market_price_snapshots
				where snapshot_date between :fromDate and :toDate and representative_price is not null
				group by aladin_item_id having count(*) >= 2
			), metadata as (
				select c.aladin_item_id as album_id, c.album_title as title, c.album_artist_name as artist_name,
					c.album_cover_image_url as cover_url, c.album_media_type as media_type,
					coalesce(c.album_genre, 'ETC') as genre, 0 as source_order, c.id as metadata_id
				from collection_items c join price_dates d on d.album_id = c.aladin_item_id
				union all
				select a.album_id, a.album_title, a.album_artist, a.album_cover_url, a.album_media_type,
					a.album_genre, 1, a.id
				from price_alerts a join price_dates d on d.album_id = a.album_id
			), ranked_metadata as (
				select metadata.*,
					row_number() over (partition by album_id order by source_order, metadata_id desc) as metadata_rank
				from metadata
			), changes as (
				select d.album_id, d.first_date, d.last_date,
					f.representative_price as start_price, l.representative_price as current_price,
					l.representative_price - f.representative_price as change_amount,
					round((l.representative_price - f.representative_price) * 100.000000 / f.representative_price, 2) as change_rate
				from price_dates d
				join market_price_snapshots f on f.aladin_item_id = d.album_id and f.snapshot_date = d.first_date
				join market_price_snapshots l on l.aladin_item_id = d.album_id and l.snapshot_date = d.last_date
			), movers as (
				select c.*, m.title, m.artist_name, m.cover_url, m.media_type, m.genre
				from changes c join ranked_metadata m on m.album_id = c.album_id and m.metadata_rank = 1
				where (:genre = '' or m.genre = :genre) and c.change_amount * :sign > 0
			)
			""";

	private final JdbcClient jdbc;
	private final Clock clock;

	@Transactional(readOnly = true)
	public PageResponse<MarketMoverResponse> find(MarketMoverDirection direction, MarketMoverPeriod period,
			MusicGenre genre, int page, int size) {
		var today = LocalDate.ofInstant(clock.instant(), CollectionValuationService.ZONE);
		var from = today.minusDays(period == MarketMoverPeriod.WEEK ? 6 : 29);
		int sign = direction == MarketMoverDirection.RISE ? 1 : -1;
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 50);
		long offset = (long) safePage * safeSize;
		long total = query("select count(*) from movers", from, today, genre, sign).query(Long.class).single();
		var items = total <= offset ? java.util.List.<MarketMoverResponse>of()
				: query("""
						select * from movers order by change_rate * :sign desc, album_id asc limit :limit offset :offset
						""", from, today, genre, sign).param("limit", safeSize).param("offset", offset)
						.query((row, index) -> new MarketMoverResponse(
								new MarketMoverAlbumResponse(row.getLong("album_id"), row.getString("title"),
										row.getString("artist_name"), MediaType.valueOf(row.getString("media_type")),
										MusicGenre.valueOf(row.getString("genre")), row.getString("cover_url")),
								row.getInt("start_price"), row.getInt("current_price"), row.getInt("change_amount"),
								row.getBigDecimal("change_rate"), row.getObject("first_date", LocalDate.class),
								row.getObject("last_date", LocalDate.class))).list();
		return new PageResponse<>(items, safePage, safeSize, total, (int) Math.ceil((double) total / safeSize),
				offset + safeSize < total);
	}

	private JdbcClient.StatementSpec query(String statement, LocalDate from, LocalDate to, MusicGenre genre, int sign) {
		return jdbc.sql(MOVERS + statement).param("fromDate", from).param("toDate", to)
				.param("genre", genre == null ? "" : genre.name()).param("sign", sign);
	}
}
