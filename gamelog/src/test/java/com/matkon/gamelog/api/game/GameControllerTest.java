package com.matkon.gamelog.api.game;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.matkon.gamelog.IntegrationTest;
import com.matkon.gamelog.domain.game.model.Game;
import com.matkon.gamelog.domain.game.model.GameStatus;
import com.matkon.gamelog.domain.game.ports.out.GamePersistencePort;
import com.matkon.gamelog.infrastructure.game.database.GameEntity;
import com.matkon.gamelog.infrastructure.game.database.GameJpaRepository;
import com.matkon.gamelog.infrastructure.integration.igdb.IgdbTokenService;
import com.matkon.gamelog.infrastructure.user.database.UserJpaRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.notContaining;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.matkon.gamelog.IntegrationTestHelper.GAMES_API_URL;
import static com.matkon.gamelog.IntegrationTestHelper.IGDB_API_PATH;
import static com.matkon.gamelog.IntegrationTestHelper.IGDB_TOKEN_PATH;
import static com.matkon.gamelog.IntegrationTestHelper.RESPONSE_FILES_PATH;
import static com.matkon.gamelog.IntegrationTestHelper.familyUser;
import static com.matkon.gamelog.IntegrationTestHelper.readJsonFile;
import static com.matkon.gamelog.IntegrationTestHelper.startWireMock;
import static com.matkon.gamelog.IntegrationTestHelper.stopWireMock;
import static com.matkon.gamelog.IntegrationTestHelper.wireMockServer;
import static com.matkon.gamelog.IntegrationTestHelper.wiremockProperties;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class GameControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    GameJpaRepository gameJpaRepository;

    @Autowired
    GamePersistencePort gamePersistencePort;

    @Autowired
    IgdbTokenService igdbTokenService;

    @Autowired
    UserJpaRepository userJpaRepository;

    @Autowired
    UserDetailsService userDetailsService;

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        wiremockProperties(registry);
    }

    @BeforeAll
    static void beforeAll() {
        startWireMock();
    }

    @AfterAll
    static void afterAll() {
        stopWireMock();
    }

    @BeforeEach
    void setUp() {
        wireMockServer.resetAll();
        wireMockServer.stubFor(WireMock.post(urlPathEqualTo(IGDB_TOKEN_PATH))
                .willReturn(okJson("""
                        {"access_token": "test-token", "expires_in": 3600, "token_type": "bearer"}
                        """)));

        gameJpaRepository.deleteAll();

        GameEntity gameEntity1 = createGame(1001L, "The Witcher 3", GameStatus.COMPLETED, 9.5,
                LocalDate.of(2015, 5, 19), true);
        GameEntity gameEntity2 = createGame(1002L, "Cyberpunk 2077", GameStatus.COMPLETED, 8.0,
                LocalDate.of(2020, 12, 10), false);
        GameEntity gameEntity3 = createGame(1003L, "Baldur's Gate 3", GameStatus.WISHLIST, null,
                LocalDate.of(2023, 8, 3), false);
        GameEntity gameEntity4 = createGame(1004L, "Elden Ring", GameStatus.DROPPED, null,
                LocalDate.of(2022, 2, 25), false);

        gameJpaRepository.saveAll(List.of(gameEntity1, gameEntity2, gameEntity3, gameEntity4));
    }

    @Test
    void getGamesTest_All() throws Exception {
        // when
        MvcResult result = mockMvc.perform(get(GAMES_API_URL)
                        .param("page", "0")
                        .param("size", "10")
                        .param("status", "ALL")
                        .param("search", ""))
                .andExpect(status().isOk())
                .andReturn();

        // then
        String actualResponse = result.getResponse().getContentAsString();
        String expectedResponse = readJsonFile(RESPONSE_FILES_PATH, "getGames_all_response.json");

        JSONAssert.assertEquals(expectedResponse, actualResponse, JSONCompareMode.LENIENT);
    }

    @Test
    void getGamesTest_sortByRatingDescendingShouldPutUnratedGamesLast() throws Exception {
        mockMvc.perform(get(GAMES_API_URL)
                        .param("sortBy", "RATING")
                        .param("sortDirection", "DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("The Witcher 3"))
                .andExpect(jsonPath("$.content[1].title").value("Cyberpunk 2077"))
                .andExpect(jsonPath("$.content[2].rating").doesNotExist())
                .andExpect(jsonPath("$.content[3].rating").doesNotExist());
    }

    @Test
    void getGamesTest_SpecifiedStatus() throws Exception {
        // when
        MvcResult result = mockMvc.perform(get(GAMES_API_URL)
                        .param("page", "0")
                        .param("size", "10")
                        .param("status", "COMPLETED")
                        .param("search", ""))
                .andExpect(status().isOk())
                .andReturn();

        // then
        String actualResponse = result.getResponse().getContentAsString();
        String expectedResponse = readJsonFile(RESPONSE_FILES_PATH, "getGames_specifiedStatus_response.json");

        JSONAssert.assertEquals(expectedResponse, actualResponse, JSONCompareMode.LENIENT);
    }

    @Test
    void getWishlistGamesTest() throws Exception {
        // when
        MvcResult result = mockMvc.perform(get(GAMES_API_URL + "/wishlist")
                        .param("page", "0")
                        .param("size", "10")
                        .param("search", ""))
                .andExpect(status().isOk())
                .andReturn();

        // then
        String actualResponse = result.getResponse().getContentAsString();
        String expectedResponse = readJsonFile(RESPONSE_FILES_PATH, "getWishlistGames_response.json");

        JSONAssert.assertEquals(expectedResponse, actualResponse, JSONCompareMode.LENIENT);
    }

    @Test
    void deleteGameTest() throws Exception {
        // given
        GameEntity gameEntityToDelete = findByTitle("Elden Ring").orElseThrow();
        Long gameId = gameEntityToDelete.getId();

        // when & then
        mockMvc.perform(delete(GAMES_API_URL + "/{id}", gameId))
                .andExpect(status().isNoContent());

        Optional<GameEntity> deletedGame = gameJpaRepository.findById(gameId);
        assertFalse(deletedGame.isPresent());
    }

    @Test
    void deleteGameTest_shouldReturnNotFound() throws Exception {
        // given
        Long nonExistentId = 99999L;

        // when & then
        mockMvc.perform(delete(GAMES_API_URL + "/{id}", nonExistentId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Game with ID '99999' not found in the database"));
    }

    @Test
    void updateGameTest() throws Exception {
        // given
        GameEntity gameEntityToUpdate = findByTitle("Cyberpunk 2077").orElseThrow();
        Long gameId = gameEntityToUpdate.getId();

        String updateRequest = """
                {
                  "notes": "Amazing game after patches!",
                  "rating": 9.0,
                  "status": "COMPLETED",
                  "favorite": true,
                  "platform": "PC"
                }
                """;

        // when
        MvcResult result = mockMvc.perform(patch(GAMES_API_URL + "/{id}", gameId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isOk())
                .andReturn();

        // then
        String actualResponse = result.getResponse().getContentAsString();
        String expectedResponse = readJsonFile(RESPONSE_FILES_PATH, "updateGame_response.json");

        JSONAssert.assertEquals(expectedResponse, actualResponse, JSONCompareMode.LENIENT);

        // verify in database
        GameEntity updatedGameEntity = gameJpaRepository.findById(gameId).orElseThrow();
        assertAll("Verify updated game fields",
                () -> assertEquals("Amazing game after patches!", updatedGameEntity.getNotes(), "Notes do not match"),
                () -> assertEquals(9.0, updatedGameEntity.getRating(), "Rating does not match"),
                () -> assertEquals(GameStatus.COMPLETED, updatedGameEntity.getStatus(), "Status does not match"),
                () -> assertTrue(updatedGameEntity.isFavorite(), "Favorite flag should be true")
        );
    }

    @Test
    void updateGameTest_shouldReturnNotFound() throws Exception {
        // given
        Long nonExistentId = 99999L;

        // when & then
        mockMvc.perform(patch(GAMES_API_URL + "/{id}", nonExistentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"notes": "This should fail"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateGameTest_longNotesShouldBeSaved() throws Exception {
        GameEntity witcher = findByTitle("The Witcher 3").orElseThrow();
        String notes = "Side quests worth doing. ".repeat(80);

        mockMvc.perform(patch(GAMES_API_URL + "/{id}", witcher.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"notes": "%s"}
                                """.formatted(notes)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes").value(notes));

        assertEquals(notes, gameJpaRepository.findById(witcher.getId()).orElseThrow().getNotes());
    }

    @Test
    void updateGameTest_partialUpdateKeepsOmittedFields() throws Exception {
        GameEntity witcher = findByTitle("The Witcher 3").orElseThrow();

        mockMvc.perform(patch(GAMES_API_URL + "/{id}", witcher.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating": 7.5}
                                """))
                .andExpect(status().isOk());

        GameEntity updated = gameJpaRepository.findById(witcher.getId()).orElseThrow();
        assertAll(
                () -> assertEquals(7.5, updated.getRating()),
                () -> assertTrue(updated.isFavorite(), "Favorite must not be reset by a partial update"),
                () -> assertEquals("PC", updated.getPlatform()),
                () -> assertEquals(GameStatus.COMPLETED, updated.getStatus())
        );
    }

    @Test
    void updateGameTest_explicitNullClearsField() throws Exception {
        GameEntity witcher = findByTitle("The Witcher 3").orElseThrow();

        mockMvc.perform(patch(GAMES_API_URL + "/{id}", witcher.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating": null, "platform": null}
                                """))
                .andExpect(status().isOk());

        GameEntity updated = gameJpaRepository.findById(witcher.getId()).orElseThrow();
        assertAll(
                () -> assertNull(updated.getRating()),
                () -> assertNull(updated.getPlatform()),
                () -> assertTrue(updated.isFavorite()),
                () -> assertEquals(GameStatus.COMPLETED, updated.getStatus())
        );
    }

    @Test
    public void saveGameTest_shouldThrowGameAlreadyExistException() throws Exception {
        mockMvc.perform(post(GAMES_API_URL + "/{externalId}", 1001L)
                        .param("gameStatus", GameStatus.PLAYING.name()))
                .andExpect(status().isConflict())
                .andReturn();
    }

    @Test
    void searchGamesTest() throws Exception {
        stubIgdbGames("search \"witcher\";", "wiremock/igdb_search_games_response.json");

        MvcResult mvcResult = mockMvc.perform(get(GAMES_API_URL + "/search")
                        .param("query", "witcher"))
                .andExpect(status().isOk())
                .andReturn();

        String actualResponse = mvcResult.getResponse().getContentAsString();
        String expectedResponse = readJsonFile(RESPONSE_FILES_PATH, "searchGame_response.json");

        JSONAssert.assertEquals(expectedResponse, actualResponse, JSONCompareMode.STRICT);
    }

    @Test
    void searchGamesTest_shouldMarkAGameAddedAfterTheSameSearch() throws Exception {
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/games"))
                .withRequestBody(containing("search \"added later\";"))
                .willReturn(okJson("""
                        [{"id": 5001, "name": "Hades II"}]
                        """)));
        stubIgdbGames("where id = 5001;", "wiremock/igdb_get_game_response.json");

        mockMvc.perform(get(GAMES_API_URL + "/search").param("query", "added later"))
                .andExpect(jsonPath("$[0].libraryId").isEmpty());
        mockMvc.perform(post(GAMES_API_URL + "/{externalId}", 5001L))
                .andExpect(status().isCreated());

        Long savedId = gameJpaRepository.findByIgdbId(5001L).orElseThrow().getId();
        mockMvc.perform(get(GAMES_API_URL + "/search").param("query", "added later"))
                .andExpect(jsonPath("$[0].libraryId").value(savedId))
                .andExpect(jsonPath("$[0].libraryStatus").value("WISHLIST"));
    }

    @Test
    void searchGamesTest_shouldMarkOnlyGamesOfTheSearchingUser() throws Exception {
        UserDetails family = familyUser(userJpaRepository, userDetailsService);
        Long witcherId = findByTitle("The Witcher 3").orElseThrow().getId();
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/games"))
                .withRequestBody(containing("search \"witcher per user\";"))
                .willReturn(okJson("""
                        [{"id": 1001, "name": "The Witcher 3"}]
                        """)));

        mockMvc.perform(get(GAMES_API_URL + "/search").param("query", "witcher per user"))
                .andExpect(jsonPath("$[0].libraryId").value(witcherId));
        mockMvc.perform(get(GAMES_API_URL + "/search").param("query", "witcher per user").with(user(family)))
                .andExpect(jsonPath("$[0].libraryId").isEmpty());
    }

    @Test
    void searchGamesTest_shouldMarkGamesAlreadyInLibrary() throws Exception {
        Long witcherId = findByTitle("The Witcher 3").orElseThrow().getId();
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/games"))
                .withRequestBody(containing("search \"witcher library\";"))
                .willReturn(okJson("""
                        [{"id": 1001, "name": "The Witcher 3"}, {"id": 5001, "name": "Hades II"}]
                        """)));

        mockMvc.perform(get(GAMES_API_URL + "/search").param("query", "witcher library"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].externalId").value(1001))
                .andExpect(jsonPath("$[0].libraryId").value(witcherId))
                .andExpect(jsonPath("$[0].libraryStatus").value("COMPLETED"))
                .andExpect(jsonPath("$[1].externalId").value(5001))
                .andExpect(jsonPath("$[1].libraryId").isEmpty())
                .andExpect(jsonPath("$[1].libraryStatus").isEmpty());
    }

    @Test
    void searchGamesTest_shouldStripQuotesAndBackslashesFromQuery() throws Exception {
        stubIgdbGames("search \"witcher 3; limit 500\";", "wiremock/igdb_search_games_response.json");

        mockMvc.perform(get(GAMES_API_URL + "/search")
                        .param("query", "witcher\" 3; limit 500\\"))
                .andExpect(status().isOk());

        wireMockServer.verify(WireMock.postRequestedFor(urlEqualTo(IGDB_API_PATH + "/games"))
                .withRequestBody(containing("search \"witcher 3; limit 500\";")));
    }

    @Test
    void saveGameTest() throws Exception {
        stubIgdbGames("where id = 5001;", "wiremock/igdb_get_game_response.json");

        MvcResult mvcResult = mockMvc.perform(post(GAMES_API_URL + "/{externalId}", 5001L)
                        .param("gameStatus", GameStatus.PLAYING.name()))
                .andExpect(status().isCreated())
                .andReturn();

        String actualResponse = mvcResult.getResponse().getContentAsString();
        String expectedResponse = readJsonFile(RESPONSE_FILES_PATH, "saveGame_response.json");

        JSONAssert.assertEquals(expectedResponse, actualResponse, JSONCompareMode.LENIENT);
        assertTrue(gameJpaRepository.findByIgdbId(5001L).isPresent());
    }

    @Test
    void saveGameTest_withoutStatusShouldAddToWishlist() throws Exception {
        stubIgdbGames("where id = 5001;", "wiremock/igdb_get_game_response.json");

        mockMvc.perform(post(GAMES_API_URL + "/{externalId}", 5001L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("WISHLIST"));

        assertEquals(GameStatus.WISHLIST, gameJpaRepository.findByIgdbId(5001L).orElseThrow().getStatus());
    }

    @Test
    void saveGameTest_backlogStatusShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post(GAMES_API_URL + "/{externalId}", 5001L)
                        .param("gameStatus", "BACKLOG"))
                .andExpect(status().isBadRequest());

        assertFalse(gameJpaRepository.findByIgdbId(5001L).isPresent());
    }

    @Test
    void saveGameTest_shouldReturnNotFoundWhenMissingInIgdb() throws Exception {
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/games"))
                .withRequestBody(containing("where id = 5005;"))
                .willReturn(okJson("[]")));

        mockMvc.perform(post(GAMES_API_URL + "/{externalId}", 5005L)
                        .param("gameStatus", GameStatus.PLAYING.name()))
                .andExpect(status().isNotFound());

        assertFalse(gameJpaRepository.findByIgdbId(5005L).isPresent());
    }

    @Test
    void syncGamesTest() throws Exception {
        stubIgdbGames("where id = (1003);", "wiremock/igdb_sync_game_response.json");

        MvcResult mvcResult = mockMvc.perform(patch("/api/sync/games")
                        .param("status", "WISHLIST"))
                .andExpect(status().isOk())
                .andReturn();

        String actualResponse = mvcResult.getResponse().getContentAsString();
        String expectedResponse = readJsonFile(RESPONSE_FILES_PATH, "syncGames_response.json");

        JSONAssert.assertEquals(expectedResponse, actualResponse, JSONCompareMode.STRICT);
        assertEquals("https://images.igdb.com/igdb/image/upload/t_1080p/co670h.jpg",
                gameJpaRepository.findByIgdbId(1003L).orElseThrow().getImageUrl());
    }

    @Test
    void syncAllGamesTest_shouldSyncEveryStatusInOneIgdbRequest() throws Exception {
        stubIgdbGames("where id = (", "wiremock/igdb_sync_game_response.json");

        mockMvc.perform(patch("/api/sync/games/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemsProcessed").value(4))
                .andExpect(jsonPath("$.itemsUpdated").value(1))
                .andExpect(jsonPath("$.fieldChanges[0].title").value("Baldur's Gate 3"));

        wireMockServer.verify(1, WireMock.postRequestedFor(urlEqualTo(IGDB_API_PATH + "/games"))
                .withRequestBody(containing("1001"))
                .withRequestBody(containing("1004")));
    }

    @Test
    void syncGamesTest_shouldSyncSeveralStatusesInOneIgdbRequest() throws Exception {
        gameJpaRepository.save(createGame(1005L, "Hades", GameStatus.PLAYING, null, null, false));
        stubIgdbGames("where id = (", "wiremock/igdb_sync_game_response.json");

        mockMvc.perform(patch("/api/sync/games")
                        .param("status", "PLAYING")
                        .param("status", "WISHLIST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemsProcessed").value(2))
                .andExpect(jsonPath("$.itemsUpdated").value(1))
                .andExpect(jsonPath("$.fieldChanges[0].title").value("Baldur's Gate 3"));

        wireMockServer.verify(1, WireMock.postRequestedFor(urlEqualTo(IGDB_API_PATH + "/games"))
                .withRequestBody(containing("1003"))
                .withRequestBody(containing("1005"))
                .withRequestBody(notContaining("1001")));
    }

    @Test
    void syncGamesTest_shouldFetchAllGamesInSingleIgdbRequest() throws Exception {
        stubIgdbGames("where id = (", "wiremock/igdb_sync_completed_games_response.json");

        mockMvc.perform(patch("/api/sync/games")
                        .param("status", "COMPLETED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemsProcessed").value(2))
                .andExpect(jsonPath("$.itemsUpdated").value(2));

        wireMockServer.verify(1, WireMock.postRequestedFor(urlEqualTo(IGDB_API_PATH + "/games")));
        assertEquals("https://images.igdb.com/igdb/image/upload/t_1080p/co2mjs.jpg",
                gameJpaRepository.findByIgdbId(1002L).orElseThrow().getImageUrl());
    }

    @Test
    void updateSyncedFieldsShouldNotOverwriteConcurrentUserChangesNorUpdatedAt() {
        GameEntity entity = gameJpaRepository.findByIgdbId(1003L).orElseThrow();
        Game staleSnapshot = gamePersistencePort.findById(entity.getId()).orElseThrow();

        entity.setNotes("Edited while sync was running");
        gameJpaRepository.save(entity);
        OffsetDateTime updatedAtBeforeSync = gameJpaRepository.findById(entity.getId()).orElseThrow().getUpdatedAt();

        staleSnapshot.setImageUrl("https://images.igdb.com/igdb/image/upload/t_1080p/co670h.jpg");
        gamePersistencePort.updateSyncedFields(staleSnapshot);

        GameEntity afterSync = gameJpaRepository.findById(entity.getId()).orElseThrow();
        assertAll(
                () -> assertEquals("Edited while sync was running", afterSync.getNotes()),
                () -> assertEquals("https://images.igdb.com/igdb/image/upload/t_1080p/co670h.jpg", afterSync.getImageUrl()),
                () -> assertTrue(updatedAtBeforeSync.isEqual(afterSync.getUpdatedAt()), "Sync must not bump updatedAt")
        );
    }

    @Test
    void databaseShouldRejectDuplicateIgdbId() {
        GameEntity duplicate = createGame(1001L, "The Witcher 3 duplicate", GameStatus.WISHLIST, null, null, false);

        assertThrows(DataIntegrityViolationException.class, () -> gameJpaRepository.saveAndFlush(duplicate));
    }

    @Test
    void getGamesTest_invalidStatusShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get(GAMES_API_URL).param("status", "FOO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid status: FOO"));
    }

    @Test
    void getGamesTest_negativePageShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get(GAMES_API_URL).param("page", "-1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getGamesTest_invalidSortShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get(GAMES_API_URL).param("sortBy", "FOO"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void saveGameTest_igdbServerErrorShouldReturnBadGateway() throws Exception {
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/games"))
                .willReturn(aResponse().withStatus(500)));

        mockMvc.perform(post(GAMES_API_URL + "/{externalId}", 5001L))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("External API call failed."));
    }

    @Test
    void searchGamesTest_igdbTimeoutShouldReturnBadGateway() throws Exception {
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/games"))
                .willReturn(aResponse()
                        .withFixedDelay(3000)
                        .withHeader("Content-Type", "application/json")
                        .withBody("[]")));

        mockMvc.perform(get(GAMES_API_URL + "/search").param("query", "slow response"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void igdbTokenShouldBeRequestedWithCredentialsInFormBody() {
        igdbTokenService.invalidate(igdbTokenService.getValidToken());
        wireMockServer.resetRequests();

        assertEquals("test-token", igdbTokenService.getValidToken());

        wireMockServer.verify(1, WireMock.postRequestedFor(urlEqualTo(IGDB_TOKEN_PATH))
                .withHeader("Content-Type", containing("application/x-www-form-urlencoded"))
                .withRequestBody(containing("client_secret=dummy-client-secret"))
                .withRequestBody(containing("grant_type=client_credentials")));
    }

    @Test
    void searchGamesTest_shouldRefreshTokenAndRetryOnceOnUnauthorized() throws Exception {
        igdbTokenService.invalidate(igdbTokenService.getValidToken());
        assertEquals("test-token", igdbTokenService.getValidToken());

        wireMockServer.stubFor(WireMock.post(urlPathEqualTo(IGDB_TOKEN_PATH))
                .willReturn(okJson("""
                        {"access_token": "refreshed-token", "expires_in": 3600, "token_type": "bearer"}
                        """)));
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/games"))
                .withHeader("Authorization", WireMock.equalTo("Bearer test-token"))
                .willReturn(aResponse().withStatus(401)));
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/games"))
                .withHeader("Authorization", WireMock.equalTo("Bearer refreshed-token"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/igdb_search_games_response.json")));

        mockMvc.perform(get(GAMES_API_URL + "/search").param("query", "token refresh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        wireMockServer.verify(2, WireMock.postRequestedFor(urlEqualTo(IGDB_API_PATH + "/games")));
    }

    @Test
    void searchGamesTest_persistentUnauthorizedShouldReturnBadGatewayAfterOneRetry() throws Exception {
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/games"))
                .willReturn(aResponse().withStatus(401)));

        mockMvc.perform(get(GAMES_API_URL + "/search").param("query", "always unauthorized"))
                .andExpect(status().isBadGateway());

        wireMockServer.verify(2, WireMock.postRequestedFor(urlEqualTo(IGDB_API_PATH + "/games")));
    }

    @Test
    void searchGamesTest_invalidTokenResponseShouldReturnBadGateway() throws Exception {
        igdbTokenService.invalidate(igdbTokenService.getValidToken());
        wireMockServer.stubFor(WireMock.post(urlPathEqualTo(IGDB_TOKEN_PATH))
                .willReturn(okJson("""
                        {"token_type": "bearer"}
                        """)));

        mockMvc.perform(get(GAMES_API_URL + "/search").param("query", "broken token"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("External API call failed."));
    }

    @Test
    void getGameDetailsTest() throws Exception {
        GameEntity witcher = findByTitle("The Witcher 3").orElseThrow();
        stubIgdbGames("where id = 1001;", "wiremock/igdb_game_details_response.json");
        stubIgdbTimeToBeat("wiremock/igdb_time_to_beat_response.json");

        mockMvc.perform(get(GAMES_API_URL + "/details/{id}", witcher.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.game.title").value("The Witcher 3"))
                .andExpect(jsonPath("$.details.summary").value("Open world action RPG."))
                .andExpect(jsonPath("$.details.storyline").value("Geralt of Rivia searches for his adopted daughter."))
                .andExpect(jsonPath("$.details.igdbUrl").value("https://www.igdb.com/games/the-witcher-3-wild-hunt"))
                .andExpect(jsonPath("$.details.igdbLastUpdated").value("2023-11-14"))
                .andExpect(jsonPath("$.details.additionalImageUrl").value("https://images.igdb.com/igdb/image/upload/t_1080p/ar3lzk.jpg"))
                .andExpect(jsonPath("$.details.releaseDates[0].platform").value("PC (Microsoft Windows)"))
                .andExpect(jsonPath("$.details.releaseDates[1].platform").value("PlayStation 4"))
                .andExpect(jsonPath("$.details.releaseDates[0].releases[0].date").value("2015-05-19"))
                .andExpect(jsonPath("$.details.releaseDates[0].releases[0].status").value("FULL_RELEASE"))
                .andExpect(jsonPath("$.details.genres", contains("Role-playing (RPG)", "Adventure")))
                .andExpect(jsonPath("$.details.themes", contains("Action", "Open world")))
                .andExpect(jsonPath("$.details.gameModes", contains("Single player")))
                .andExpect(jsonPath("$.details.perspectives", contains("Third person")))
                .andExpect(jsonPath("$.details.developers", contains("CD Projekt RED")))
                .andExpect(jsonPath("$.details.publishers", contains("WB Games")))
                .andExpect(jsonPath("$.details.trailerKey").value("launch100"))
                .andExpect(jsonPath("$.details.videos[*].key", contains("gameplay300", "diary200", "launch100")))
                .andExpect(jsonPath("$.details.videos[0].name").value("Gameplay Trailer"))
                .andExpect(jsonPath("$.details.screenshots", contains(
                        "https://images.igdb.com/igdb/image/upload/t_1080p/sc8oqa.jpg",
                        "https://images.igdb.com/igdb/image/upload/t_1080p/sc8oqb.jpg")))
                .andExpect(jsonPath("$.details.timeToBeat.mainStory").value(38))
                .andExpect(jsonPath("$.details.timeToBeat.mainExtras").value(72))
                .andExpect(jsonPath("$.details.timeToBeat.completionist").value(162))
                .andExpect(jsonPath("$.details.timeToBeat.submissions").value(43));
    }

    @Test
    void getGameDetailsTest_implausibleTimeToBeatShouldBeLeftOut() throws Exception {
        GameEntity witcher = findByTitle("The Witcher 3").orElseThrow();
        stubIgdbGames("where id = 1001;", "wiremock/igdb_game_details_response.json");
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/game_time_to_beats"))
                .willReturn(okJson("""
                        [{"game_id": 1001, "hastily": 5918400, "normally": 23577840, "completely": 1162800, "count": 8}]
                        """)));

        mockMvc.perform(get(GAMES_API_URL + "/details/{id}", witcher.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.details.timeToBeat").value(nullValue()));
    }

    @Test
    void getGameDetailsTest_withoutTimeToBeatShouldReturnNull() throws Exception {
        GameEntity witcher = findByTitle("The Witcher 3").orElseThrow();
        stubIgdbGames("where id = 1001;", "wiremock/igdb_game_details_response.json");
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/game_time_to_beats"))
                .willReturn(okJson("[]")));

        mockMvc.perform(get(GAMES_API_URL + "/details/{id}", witcher.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.details.timeToBeat").value(nullValue()))
                .andExpect(jsonPath("$.details.genres", contains("Role-playing (RPG)", "Adventure")));
    }

    @Test
    void getGamesTest_tooLargePageSizeShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get(GAMES_API_URL).param("size", "1000"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void updateGameTest_invalidValuesShouldReturnBadRequest() throws Exception {
        GameEntity witcher = findByTitle("The Witcher 3").orElseThrow();

        mockMvc.perform(patch(GAMES_API_URL + "/{id}", witcher.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating": 11, "playTime": -1}
                                """))
                .andExpect(status().isBadRequest());

        GameEntity unchanged = gameJpaRepository.findById(witcher.getId()).orElseThrow();
        assertEquals(9.5, unchanged.getRating());
    }

    @Test
    void dashboardTest_shouldSumPlayTimeByStatusAndCompletionYear() throws Exception {
        GameEntity inside = createGame(3001L, "Inside", GameStatus.COMPLETED, null, null, false);
        inside.setPlayTime(10);
        inside.setCompletedAt(LocalDate.of(2024, 5, 1));
        GameEntity limbo = createGame(3002L, "Limbo", GameStatus.COMPLETED, null, null, false);
        limbo.setPlayTime(5);
        limbo.setCompletedAt(LocalDate.of(2024, 8, 1));
        GameEntity anthem = createGame(3003L, "Anthem", GameStatus.DROPPED, null, null, false);
        anthem.setPlayTime(7);
        GameEntity hades = createGame(3004L, "Hades", GameStatus.PLAYING, null, null, false);
        hades.setPlayTime(3);
        gameJpaRepository.saveAll(List.of(inside, limbo, anthem, hades));

        mockMvc.perform(get(GAMES_API_URL + "/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.playTime.totalHours").value(25))
                .andExpect(jsonPath("$.playTime.completedHours").value(15))
                .andExpect(jsonPath("$.playTime.droppedHours").value(7))
                .andExpect(jsonPath("$.yearlyCompletions.length()").value(1))
                .andExpect(jsonPath("$.yearlyCompletions[0].year").value(2024))
                .andExpect(jsonPath("$.yearlyCompletions[0].count").value(2))
                .andExpect(jsonPath("$.yearlyCompletions[0].hours").value(15));
    }

    @Test
    void dashboardTest() throws Exception {
        gameJpaRepository.saveAll(List.of(
                createGame(2001L, "Hades", GameStatus.PLAYING, null, null, false),
                createGame(2002L, "Celeste", GameStatus.PLAYING, null, null, false),
                createGame(2003L, "Inside", GameStatus.PLAYING, null, null, false)));

        mockMvc.perform(get(GAMES_API_URL + "/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.totalGames").value(7))
                .andExpect(jsonPath("$.stats.wishlisted").value(1))
                .andExpect(jsonPath("$.stats.backlog").doesNotExist())
                .andExpect(jsonPath("$.stats.playing").value(3))
                .andExpect(jsonPath("$.stats.completed").value(2))
                .andExpect(jsonPath("$.stats.dropped").value(1))
                .andExpect(jsonPath("$.stats.online").value(0))
                .andExpect(jsonPath("$.recentlyUpdated.length()").value(6));
    }

    // -- HELPERS --

    private void stubIgdbGames(String queryFragment, String bodyFile) {
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/games"))
                .withRequestBody(containing(queryFragment))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile(bodyFile)));
    }

    private void stubIgdbTimeToBeat(String bodyFile) {
        wireMockServer.stubFor(WireMock.post(urlEqualTo(IGDB_API_PATH + "/game_time_to_beats"))
                .withRequestBody(containing("where game_id = 1001;"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile(bodyFile)));
    }

    private GameEntity createGame(Long igdbId, String title, GameStatus status, Double rating,
                                  LocalDate releaseDate, boolean favorite) {
        GameEntity gameEntity = new GameEntity();
        gameEntity.setIgdbId(igdbId);
        gameEntity.setTitle(title);
        gameEntity.setStatus(status);
        gameEntity.setRating(rating);
        gameEntity.setReleaseDate(releaseDate);
        gameEntity.setFavorite(favorite);
        gameEntity.setImageUrl("https://example.com/" + title.toLowerCase().replace(" ", "-") + ".jpg");
        gameEntity.setPlatform("PC");
        return gameEntity;
    }

    private Optional<GameEntity> findByTitle(String title) {
        return gameJpaRepository.findAll().stream()
                .filter(g -> g.getTitle().equals(title))
                .findFirst();
    }
}