package com.discpedia.controller.v1;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class V1ControllerSkeletonTests {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(
				new V1AuthController(),
				new V1HomeController(),
				new V1AlbumController(),
				new V1CollectionController())
				.build();
	}

	@Test
	void homeReturnsSampleApiResponse() throws Exception {
		mockMvc.perform(get("/api/v1/home"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value("Home feed retrieved"))
				.andExpect(jsonPath("$.data.headline.albumId").value(101));
	}

	@Test
	void loginReturnsSampleUser() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login")
						.contentType("application/json")
						.content("""
								{
								  "userId": "alice",
								  "password": "password1234"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value("Login completed successfully"))
				.andExpect(jsonPath("$.data.userId").value("alice"));
	}

	@Test
	void albumsReturnsSamplePage() throws Exception {
		mockMvc.perform(get("/api/v1/albums"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.items[0].albumId").value(201))
				.andExpect(jsonPath("$.data.page").value(0));
	}

	@Test
	void createCollectionReturnsCreatedSample() throws Exception {
		mockMvc.perform(post("/api/v1/collections")
						.contentType("application/json")
						.content("""
								{
								  "albumId": 201,
								  "status": "OWNED",
								  "condition": "SEALED",
								  "purchasePrice": 45000
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value("Collection item created"))
				.andExpect(jsonPath("$.data.collectionItemId").value(1001));
	}
}
