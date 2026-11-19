package com.discpedia.service.v1;

import com.discpedia.dto.v1.ApiEnums.MediaType;
import com.discpedia.dto.v1.ApiEnums.MusicGenre;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1NewReleaseDtos.NewReleaseResponse;

public interface NewReleaseFeed {

	PageResponse<NewReleaseResponse> newReleases(MediaType mediaType, MusicGenre genre, int page, int size);
}
