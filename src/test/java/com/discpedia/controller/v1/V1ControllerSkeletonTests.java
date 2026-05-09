package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1AlbumDtos.AlbumSummaryResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionCreatedResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CreateCollectionRequest;
import com.discpedia.dto.v1.V1HomeDtos.HomeFeedResponse;
import com.discpedia.service.v1.V1AlbumService;
import com.discpedia.service.v1.V1CollectionService;
import com.discpedia.service.v1.V1HomeService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;

@ExtendWith(MockitoExtension.class)
class V1ControllerSkeletonTests {

	@Mock
	private V1HomeService homeService;

	@Mock
	private V1AlbumService albumService;

	@Mock
	private V1CollectionService collectionService;

	@Test
	void homeDelegatesToService() {
		V1HomeController controller = new V1HomeController(homeService);
		HomeFeedResponse feed = new HomeFeedResponse(null, List.of(), List.of(), List.of(), List.of());
		when(homeService.home(1L, 10, 10, 10, 10)).thenReturn(feed);

		ApiResponse<HomeFeedResponse> response = controller.home(jwt(), 10, 10, 10, 10);

		assertThat(response.success()).isTrue();
		assertThat(response.data()).isSameAs(feed);
	}

	@Test
	void albumsDelegatesToService() {
		V1AlbumController controller = new V1AlbumController(albumService);
		PageResponse<AlbumSummaryResponse> page = new PageResponse<>(List.of(), 0, 20, 0, 0, false);
		when(albumService.albums(any(), any(), any(), any(), any(), anyInt(), anyInt(), any())).thenReturn(page);

		ApiResponse<PageResponse<AlbumSummaryResponse>> response = controller.albums(null, null, null, null, null, 0, 20, null);

		assertThat(response.success()).isTrue();
		assertThat(response.data()).isSameAs(page);
	}

	@Test
	void createCollectionReturnsCreatedResponse() {
		V1CollectionController controller = new V1CollectionController(collectionService);
		CreateCollectionRequest request = new CreateCollectionRequest(
				201L,
				CollectionStatus.OWNED,
				AlbumCondition.SEALED,
				45000,
				null,
				null,
				null);
		when(collectionService.create(eq(1L), eq(request))).thenReturn(new CollectionCreatedResponse(1001));

		var response = controller.createCollection(jwt(), request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
		assertThat(response.getBody()).isNotNull();
		assertThat(response.getBody().data().collectionItemId()).isEqualTo(1001);
		verify(collectionService).create(1L, request);
	}

	private static Jwt jwt() {
		return Jwt.withTokenValue("token")
				.header("alg", "none")
				.subject("1")
				.build();
	}
}
