package com.discpedia.dto.v1;

import com.discpedia.dto.v1.ApiEnums.AlbumStatus;
import com.discpedia.dto.v1.ApiEnums.MediaType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class V1HomeDtos {

	private V1HomeDtos() {
	}

	public record HomeFeedResponse(
			HomeHeadlineResponse headline,
			List<HomeAlbumResponse> newReleases,
			List<HomeMarketAlbumResponse> usedMarketAlbums,
			List<HomeTrendingCommentResponse> trendingComments,
			List<HomeFavoriteArtistNewsResponse> favoriteArtistNews) {
	}

	public record HomeHeadlineResponse(
			AlbumStatus type,
			@Schema(example = "한로로 -이상비행 LP 리프레스") String title,
			@Schema(example = "예약판매 오늘 14:00 시작!") String subtitle,
			@Schema(example = "101") long albumId) {
	}

	public record HomeAlbumResponse(
			@Schema(example = "201") long albumId,
			@Schema(example = "리스트 : 피아노 협주곡 1번 / 라벨 : 피아노 협주곡") String title,
			@Schema(example = "리스트") String artistName,
			@Schema(example = "2026-03-31") LocalDate releaseDate,
			MediaType mediaType,
			AlbumStatus status,
			@Schema(example = "https://cdn.example.com/albums/201.jpg") String coverImageUrl) {
	}

	public record HomeMarketAlbumResponse(
			@Schema(example = "301") long albumId,
			@Schema(example = "EP 3집 자몽살구클럽") String title,
			@Schema(example = "한로로") String artistName,
			MediaType mediaType,
			@Schema(example = "https://cdn.example.com/albums/301.jpg") String coverImageUrl,
			@Schema(example = "19000") int lowestPrice,
			@Schema(example = "6") int listingCount) {
	}

	public record HomeTrendingCommentResponse(
			@Schema(example = "401") long reviewId,
			@Schema(example = "302") long albumId,
			@Schema(example = "정규 4집 개화") String albumTitle,
			@Schema(example = "악뮤") String artistName,
			@Schema(example = "이리땅") String writerNickname,
			@Schema(example = "5") int rating,
			@Schema(example = "좋음, 좋음, 좋음!") String content,
			@Schema(example = "1993") int likeCount,
			@Schema(example = "20") int commentCount,
			@Schema(example = "2026-04-05T12:00:00") LocalDateTime createdAt) {
	}

	public record HomeFavoriteArtistNewsResponse(
			@Schema(example = "501") long newsId,
			@Schema(example = "1") long artistId,
			@Schema(example = "한로로") String artistName,
			@Schema(example = "한로로-자몽살구 클럽") String title,
			@Schema(example = "정규 1집 발매 예정") String description,
			MediaType mediaType,
			@Schema(example = "관심 아티스트") String tag,
			@Schema(example = "101") long albumId) {
	}
}
