package com.discpedia.controller.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.discpedia.dto.v1.ApiEnums.AlbumCondition;
import com.discpedia.dto.v1.ApiEnums.CollectionStatus;
import com.discpedia.dto.v1.ApiResponse;
import com.discpedia.dto.v1.PageResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CollectionCreatedResponse;
import com.discpedia.dto.v1.V1CollectionDtos.CreateCollectionRequest;
import com.discpedia.dto.v1.V1NewReleaseDtos.NewReleaseResponse;
import com.discpedia.service.v1.V1AlbumService;
import com.discpedia.service.v1.V1CollectionService;
import com.discpedia.service.v1.V1MarketService;
import com.discpedia.service.v1.V1NewReleaseService;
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
	private V1NewReleaseService newReleaseService;

	@Mock
	private V1AlbumService albumService;

	@Mock
	private V1MarketService marketService;

	@Mock
	private V1CollectionService collectionService;

	@Test
	void newReleasesDelegatesToService() {
		V1AladinController controller = new V1AladinController(albumService, newReleaseService, marketService);
		PageResponse<NewReleaseResponse> page = new PageResponse<>(List.of(), 0, 20, 0, 0, false);
		when(newReleaseService.newReleases(null, null, 0, 20)).thenReturn(page);

		ApiResponse<PageResponse<NewReleaseResponse>> response = controller.newReleases(null, null, 0, 20);

		assertThat(response.success()).isTrue();
		assertThat(response.data()).isSameAs(page);
	}

	@Test
	void createCollectionReturnsCreatedResponse() {
		V1CollectionController controller = new V1CollectionController(collectionService);
		CreateCollectionRequest request = new CreateCollectionRequest(
				111222333L,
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
