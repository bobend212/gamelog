package com.matkon.gamelog.api.tvshow;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.matkon.gamelog.IntegrationTest;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import com.matkon.gamelog.infrastructure.common.database.VodProviderJpaRepository;
import com.matkon.gamelog.infrastructure.tvshow.database.ScheduledEpisodeEmbeddable;
import com.matkon.gamelog.infrastructure.tvshow.database.SeasonEntity;
import com.matkon.gamelog.infrastructure.tvshow.database.TVShowEntity;
import com.matkon.gamelog.infrastructure.tvshow.database.TVShowJpaRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.matkon.gamelog.IntegrationTestHelper.startWireMock;
import static com.matkon.gamelog.IntegrationTestHelper.stopWireMock;
import static com.matkon.gamelog.IntegrationTestHelper.subscribeOnly;
import static com.matkon.gamelog.IntegrationTestHelper.wireMockServer;
import static com.matkon.gamelog.IntegrationTestHelper.wiremockProperties;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class TVShowControllerTest {

    private static final String TV_SHOWS_API_URL = "/api/tv-shows";
    private static final OffsetDateTime UPDATED_AT = OffsetDateTime.of(2020, 1, 1, 10, 0, 0, 0, ZoneOffset.UTC);

    @Autowired
    MockMvc mockMvc;

    @Autowired
    TVShowJpaRepository tvShowJpaRepository;

    @Autowired
    VodProviderJpaRepository vodProviderJpaRepository;

    private Long tvShowId;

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
        tvShowJpaRepository.deleteAll();
        subscribeOnly(vodProviderJpaRepository);

        TVShowEntity tvShow = new TVShowEntity();
        tvShow.setTmdbId(1396L);
        tvShow.setName("Breaking Bad");
        tvShow.setNumberOfEpisodes(20);
        tvShow.setNumberOfSeasons(2);
        tvShow.setTrackingType(TrackingType.WATCHING);
        tvShow.setUpdatedAt(UPDATED_AT);
        tvShow.getVodProviders().add(vodProviderJpaRepository.findById(8L).orElseThrow());
        tvShow.addSeason(createSeason(1, 7, 7));
        tvShow.addSeason(createSeason(2, 13, 3));
        tvShowId = tvShowJpaRepository.save(tvShow).getId();
    }

    @Test
    void getAllTVShowsTest() throws Exception {
        mockMvc.perform(get(TV_SHOWS_API_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Breaking Bad"))
                .andExpect(jsonPath("$.content[0].totalWatchedEpisodes").value(10))
                .andExpect(jsonPath("$.content[0].nextEpisode").value("S02:E04"))
                .andExpect(jsonPath("$.content[0].vodProviders[0].id").value(8))
                .andExpect(jsonPath("$.content[0].vodProviders[0].name").value("Netflix"));
    }

    @Test
    void getAllTVShowsTest_shouldReturnAirDateOfTheSeasonWithTheNextEpisode() throws Exception {
        TVShowEntity tvShow = new TVShowEntity();
        tvShow.setTmdbId(66732L);
        tvShow.setName("Stranger Things");
        tvShow.setNumberOfEpisodes(8);
        tvShow.setNumberOfSeasons(2);
        tvShow.setTrackingType(TrackingType.UP_TO_DATE);
        tvShow.setUpdatedAt(UPDATED_AT);
        SeasonEntity watched = createSeason(1, 8, 8);
        watched.setAirDate(LocalDate.of(2016, 7, 15));
        SeasonEntity announced = createSeason(2, 9, 0);
        announced.setAirDate(LocalDate.of(2027, 10, 27));
        tvShow.addSeason(announced);
        tvShow.addSeason(watched);
        tvShowJpaRepository.save(tvShow);

        mockMvc.perform(get(TV_SHOWS_API_URL).param("trackingType", "UP_TO_DATE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nextEpisode").value("S02:E01"))
                .andExpect(jsonPath("$.content[0].nextEpisodeAired").value(false))
                .andExpect(jsonPath("$.content[0].nextEpisodeAirDate").value("2027-10-27"))
                .andExpect(jsonPath("$.content[0].numberOfEpisodes").value(17));
    }

    @Test
    void getTVShowTest_shouldNotOfferAnEpisodeThatHasNotAiredYet() throws Exception {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        Long id = saveAiringShow(tomorrow);

        mockMvc.perform(get(TV_SHOWS_API_URL).param("search", "Tulsa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nextEpisode").value("S01:E07"))
                .andExpect(jsonPath("$.content[0].nextEpisodeAired").value(false))
                .andExpect(jsonPath("$.content[0].nextEpisodeAirDate").value(tomorrow.toString()))
                .andExpect(jsonPath("$.content[0].numberOfEpisodes").value(10))
                .andExpect(jsonPath("$.content[0].airedEpisodes").value(6))
                .andExpect(jsonPath("$.content[0].percentageProgress").value(60));

        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seasons[0].airedEpisodeCount").value(6))
                .andExpect(jsonPath("$.nextEpisodeAired").value(false));
    }

    @Test
    void getTVShowTest_shouldOfferTheNextEpisodeOnceItsAirDateHasPassed() throws Exception {
        saveAiringShow(LocalDate.now().minusDays(1));

        mockMvc.perform(get(TV_SHOWS_API_URL).param("search", "Tulsa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nextEpisode").value("S01:E07"))
                .andExpect(jsonPath("$.content[0].nextEpisodeAired").value(true))
                .andExpect(jsonPath("$.content[0].nextEpisodeAirDate").isEmpty());
    }

    @Test
    void updateTrackingTypeTest_toCompletedShouldMarkOnlyAiredEpisodesWatched() throws Exception {
        Long id = saveAiringShow(LocalDate.now().plusDays(1));

        mockMvc.perform(patch(TV_SHOWS_API_URL + "/{id}", id).param("trackingType", "COMPLETED"))
                .andExpect(status().isOk());

        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}", id))
                .andExpect(jsonPath("$.totalWatchedEpisodes").value(6))
                .andExpect(jsonPath("$.nextEpisode").value("S01:E07"));
    }

    @Test
    void syncAllTVShowsTest_shouldStoreEpisodesToAirAndClampWatchedCount() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1396"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id": 1396, "name": "Breaking Bad", "number_of_episodes": 18, "number_of_seasons": 2,
                                 "seasons": [
                                   {"name": "Season 1", "season_number": 1, "episode_count": 5, "air_date": "2008-01-20"},
                                   {"name": "Season 2", "season_number": 2, "episode_count": 13, "air_date": "2009-03-08"}],
                                 "last_episode_to_air": {"season_number": 2, "episode_number": 13, "air_date": "2009-05-31"},
                                 "next_episode_to_air": null}
                                """)));

        mockMvc.perform(patch("/api/sync/tv-shows/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fieldChanges[?(@.fieldName == 'Watched')].newValue").value("5"))
                .andExpect(jsonPath("$.fieldChanges[?(@.fieldName == 'Last aired episode')].newValue")
                        .value("S02E13 (2009-05-31)"));

        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}", tvShowId))
                .andExpect(jsonPath("$.totalWatchedEpisodes").value(8))
                .andExpect(jsonPath("$.numberOfEpisodes").value(18))
                .andExpect(jsonPath("$.nextEpisode").value("S02:E04"))
                .andExpect(jsonPath("$.nextEpisodeAired").value(true));
    }

    @Test
    void getAllTVShowsTest_shouldFilterByProviderAndTrackingType() throws Exception {
        saveShow(1399L, "Game of Thrones", TrackingType.WATCHING, 1899L);
        saveShow(66732L, "Stranger Things", TrackingType.COMPLETED, 8L);

        mockMvc.perform(get(TV_SHOWS_API_URL).param("provider", "8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get(TV_SHOWS_API_URL).param("provider", "8").param("trackingType", "WATCHING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Breaking Bad"));
    }

    @Test
    void getAllTVShowsTest_shouldFilterByAnyOfTheSubscribedServices() throws Exception {
        saveShow(1399L, "Game of Thrones", TrackingType.WATCHING, 1899L);
        saveShow(66732L, "Stranger Things", TrackingType.COMPLETED, 337L);
        saveShow(1500L, "Severance", TrackingType.WISHLIST, 350L);
        subscribeOnly(vodProviderJpaRepository, 1899L, 337L);

        mockMvc.perform(get(TV_SHOWS_API_URL).param("subscribed", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].name", containsInAnyOrder("Game of Thrones", "Stranger Things")));

        mockMvc.perform(get(TV_SHOWS_API_URL).param("subscribed", "true").param("trackingType", "COMPLETED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Stranger Things"));
    }

    @Test
    void getAllTVShowsTest_shouldSortByTitleOfTheChosenLanguage() throws Exception {
        saveSortableShow(1399L, "Gra o tron", "Game of Thrones", LocalDate.of(2011, 4, 17), UPDATED_AT.plusDays(1));
        saveSortableShow(71446L, "Dom z papieru", "La casa de papel", LocalDate.of(2017, 5, 2), UPDATED_AT.plusDays(2));

        mockMvc.perform(get(TV_SHOWS_API_URL).param("sortBy", "TITLE").param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Breaking Bad", "Dom z papieru", "Gra o tron")));

        mockMvc.perform(get(TV_SHOWS_API_URL).param("sortBy", "TITLE").param("sortDirection", "DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Gra o tron", "Dom z papieru", "Breaking Bad")));

        mockMvc.perform(get(TV_SHOWS_API_URL).param("sortBy", "TITLE").param("sortDirection", "ASC")
                        .param("language", "ORIGINAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Breaking Bad", "Gra o tron", "Dom z papieru")));
    }

    @Test
    void getAllTVShowsTest_shouldSortByFirstAirDateWithUnknownDatesLast() throws Exception {
        saveSortableShow(1399L, "Gra o tron", "Game of Thrones", LocalDate.of(2011, 4, 17), UPDATED_AT.plusDays(1));
        saveSortableShow(71446L, "Dom z papieru", "La casa de papel", LocalDate.of(2017, 5, 2), UPDATED_AT.plusDays(2));

        mockMvc.perform(get(TV_SHOWS_API_URL).param("sortBy", "FIRST_AIR_DATE").param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Gra o tron", "Dom z papieru", "Breaking Bad")));

        mockMvc.perform(get(TV_SHOWS_API_URL).param("sortBy", "FIRST_AIR_DATE").param("sortDirection", "DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Dom z papieru", "Gra o tron", "Breaking Bad")));
    }

    @Test
    void getAllTVShowsTest_shouldSortByLastUpdateOrDateAdded() throws Exception {
        saveSortableShow(1399L, "Gra o tron", "Game of Thrones", LocalDate.of(2011, 4, 17), UPDATED_AT.plusDays(2));
        saveSortableShow(71446L, "Dom z papieru", "La casa de papel", LocalDate.of(2017, 5, 2), UPDATED_AT.plusDays(1));

        mockMvc.perform(get(TV_SHOWS_API_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Gra o tron", "Dom z papieru", "Breaking Bad")));

        mockMvc.perform(get(TV_SHOWS_API_URL).param("sortBy", "UPDATED_AT").param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Breaking Bad", "Dom z papieru", "Gra o tron")));

        mockMvc.perform(get(TV_SHOWS_API_URL).param("sortBy", "CREATED_AT").param("sortDirection", "DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Dom z papieru", "Gra o tron", "Breaking Bad")));

        mockMvc.perform(get(TV_SHOWS_API_URL).param("sortBy", "CREATED_AT").param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Breaking Bad", "Gra o tron", "Dom z papieru")));
    }

    @Test
    void getAllTVShowsTest_invalidSortShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get(TV_SHOWS_API_URL).param("sortBy", "FOO"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(TV_SHOWS_API_URL).param("sortDirection", "UP"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getStatsTest_shouldCountOnlyShowsOnTheSubscribedServices() throws Exception {
        saveShow(1399L, "Game of Thrones", TrackingType.WATCHING, 1899L);
        saveShow(66732L, "Stranger Things", TrackingType.COMPLETED, 337L);
        subscribeOnly(vodProviderJpaRepository, 1899L);

        mockMvc.perform(get(TV_SHOWS_API_URL + "/stats").param("subscribed", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.watching").value(1))
                .andExpect(jsonPath("$.completed").value(0));
    }

    @Test
    void saveTVShowTest_shouldKeepTheSubscriptionOfAKnownService() throws Exception {
        subscribeOnly(vodProviderJpaRepository, 1899L);
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1399"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_tv_show_sync_response.json")));

        mockMvc.perform(post(TV_SHOWS_API_URL + "/{tmdbId}", 1399L))
                .andExpect(status().isCreated());

        assertTrue(vodProviderJpaRepository.findById(1899L).orElseThrow().isSubscribed());
    }

    @Test
    void getProvidersTest_shouldCountShowsPerProviderForTrackingType() throws Exception {
        saveShow(1399L, "Game of Thrones", TrackingType.WATCHING, 1899L);
        saveShow(66732L, "Stranger Things", TrackingType.COMPLETED, 8L);

        mockMvc.perform(get(TV_SHOWS_API_URL + "/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(8))
                .andExpect(jsonPath("$[0].name").value("Netflix"))
                .andExpect(jsonPath("$[0].logoPath").isString())
                .andExpect(jsonPath("$[0].count").value(2))
                .andExpect(jsonPath("$[1].name").value("HBO Max"))
                .andExpect(jsonPath("$[1].count").value(1));

        mockMvc.perform(get(TV_SHOWS_API_URL + "/providers").param("trackingType", "COMPLETED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Netflix"))
                .andExpect(jsonPath("$[0].count").value(1));
    }

    @Test
    void getSingleTVShowTest() throws Exception {
        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}", tvShowId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seasons.length()").value(2))
                .andExpect(jsonPath("$.percentageProgress").value(50));
    }

    @Test
    void getSingleTVShowTest_shouldHaveNoOverallRatingWhenNoSeasonIsRated() throws Exception {
        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}", tvShowId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ratingOverall").isEmpty());
    }

    @Test
    void getStatsTest_shouldCountShowsPerTrackingType() throws Exception {
        TVShowEntity wishlisted = new TVShowEntity();
        wishlisted.setTmdbId(1500L);
        wishlisted.setName("Severance");
        wishlisted.setTrackingType(TrackingType.WISHLIST);
        wishlisted.setUpdatedAt(UPDATED_AT);
        tvShowJpaRepository.save(wishlisted);

        mockMvc.perform(get(TV_SHOWS_API_URL + "/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.watching").value(1))
                .andExpect(jsonPath("$.wishlist").value(1))
                .andExpect(jsonPath("$.upToDate").value(0))
                .andExpect(jsonPath("$.completed").value(0))
                .andExpect(jsonPath("$.onHold").value(0))
                .andExpect(jsonPath("$.dropped").value(0));
    }

    @Test
    void getStatsTest_shouldCountOnlyShowsOnTheGivenProvider() throws Exception {
        saveShow(1399L, "Game of Thrones", TrackingType.WATCHING, 1899L);
        saveShow(66732L, "Stranger Things", TrackingType.COMPLETED, 8L);

        mockMvc.perform(get(TV_SHOWS_API_URL + "/stats").param("provider", "8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.watching").value(1))
                .andExpect(jsonPath("$.completed").value(1));
    }

    @Test
    void updateTrackingTypeTest_toCompletedShouldMarkAllEpisodesWatched() throws Exception {
        mockMvc.perform(patch(TV_SHOWS_API_URL + "/{id}", tvShowId)
                        .param("trackingType", "COMPLETED"))
                .andExpect(status().isOk());

        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}", tvShowId))
                .andExpect(jsonPath("$.totalWatchedEpisodes").value(20))
                .andExpect(jsonPath("$.percentageProgress").value(100))
                .andExpect(jsonPath("$.nextEpisode").isEmpty());
    }

    @Test
    void saveTVShowTest_asCompletedShouldMarkAllEpisodesWatched() throws Exception {
        tvShowJpaRepository.deleteAll();
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1396"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_tv_show_with_seasons_response.json")));

        mockMvc.perform(post(TV_SHOWS_API_URL + "/{tmdbId}", 1396L)
                        .param("trackingType", "COMPLETED"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trackingType").value("COMPLETED"))
                .andExpect(jsonPath("$.totalWatchedEpisodes").value(20))
                .andExpect(jsonPath("$.nextEpisode").isEmpty());
    }

    @Test
    void updateTrackingTypeTest_shouldBumpUpdatedAt() throws Exception {
        mockMvc.perform(patch(TV_SHOWS_API_URL + "/{id}", tvShowId)
                        .param("trackingType", "COMPLETED"))
                .andExpect(status().isOk());

        TVShowEntity updated = tvShowJpaRepository.findById(tvShowId).orElseThrow();
        assertEquals(TrackingType.COMPLETED, updated.getTrackingType());
        assertTrue(updated.getUpdatedAt().isAfter(UPDATED_AT));
        wireMockServer.verify(0, WireMock.getRequestedFor(urlPathMatching("/tv/.*")));
    }

    @Test
    void updateTrackingTypeTest_fromWishlistShouldCreateSeasons() throws Exception {
        TVShowEntity wishlisted = new TVShowEntity();
        wishlisted.setTmdbId(1397L);
        wishlisted.setName("Breaking Bad");
        wishlisted.setTrackingType(TrackingType.WISHLIST);
        wishlisted.setUpdatedAt(UPDATED_AT);
        Long wishlistedId = tvShowJpaRepository.save(wishlisted).getId();

        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1397"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_tv_show_with_seasons_response.json")));

        mockMvc.perform(patch(TV_SHOWS_API_URL + "/{id}", wishlistedId)
                        .param("trackingType", "WATCHING"))
                .andExpect(status().isOk());

        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}", wishlistedId))
                .andExpect(jsonPath("$.trackingType").value("WATCHING"))
                .andExpect(jsonPath("$.numberOfEpisodes").value(20))
                .andExpect(jsonPath("$.seasons.length()").value(2))
                .andExpect(jsonPath("$.nextEpisode").value("S01:E01"));
    }

    @Test
    void searchTVShowsTest_shouldReturnEmptyListWhenNothingFound() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/search/tv"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"page\": 1, \"results\": []}")));

        mockMvc.perform(get(TV_SHOWS_API_URL + "/search").param("query", "non-existing-title"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void searchTVShowsTest_shouldMarkShowsAlreadyInLibrary() throws Exception {
        stubTmdbSearch("breaking library", """
                {"page": 1, "results": [{"id": 1396, "name": "Breaking Bad", "original_name": "Breaking Bad"},
                 {"id": 95396, "name": "Rozdzielenie", "original_name": "Severance"}]}
                """);

        mockMvc.perform(get(TV_SHOWS_API_URL + "/search").param("query", "breaking library"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tmdbId").value(1396))
                .andExpect(jsonPath("$[1].name").value("Rozdzielenie"))
                .andExpect(jsonPath("$[1].originalName").value("Severance"))
                .andExpect(jsonPath("$[0].libraryId").value(tvShowId))
                .andExpect(jsonPath("$[0].libraryTrackingType").value("WATCHING"))
                .andExpect(jsonPath("$[1].tmdbId").value(95396))
                .andExpect(jsonPath("$[1].libraryId").isEmpty())
                .andExpect(jsonPath("$[1].libraryTrackingType").isEmpty());
    }

    @Test
    void searchTVShowsTest_shouldMarkAShowAddedAfterTheSameSearch() throws Exception {
        tvShowJpaRepository.deleteAll();
        stubTmdbSearch("added later", """
                {"page": 1, "results": [{"id": 1396, "name": "Breaking Bad"}]}
                """);
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1396"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_tv_show_with_seasons_response.json")));

        mockMvc.perform(get(TV_SHOWS_API_URL + "/search").param("query", "added later"))
                .andExpect(jsonPath("$[0].libraryId").isEmpty());
        mockMvc.perform(post(TV_SHOWS_API_URL + "/{tmdbId}", 1396L).param("trackingType", "WISHLIST"))
                .andExpect(status().isCreated());

        Long savedId = tvShowJpaRepository.findAll().getFirst().getId();
        mockMvc.perform(get(TV_SHOWS_API_URL + "/search").param("query", "added later"))
                .andExpect(jsonPath("$[0].libraryId").value(savedId))
                .andExpect(jsonPath("$[0].libraryTrackingType").value("WISHLIST"));
    }

    @Test
    void syncAllTVShowsTest_shouldSyncEveryTrackingType() throws Exception {
        TVShowEntity wishlisted = new TVShowEntity();
        wishlisted.setTmdbId(1397L);
        wishlisted.setName("Better Call Saul");
        wishlisted.setTrackingType(TrackingType.WISHLIST);
        wishlisted.setUpdatedAt(UPDATED_AT);
        tvShowJpaRepository.save(wishlisted);
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/tv/139[67]"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_tv_show_with_seasons_response.json")));

        mockMvc.perform(patch("/api/sync/tv-shows/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemsProcessed").value(2));

        wireMockServer.verify(1, WireMock.getRequestedFor(urlPathEqualTo("/tv/1396")));
        wireMockServer.verify(1, WireMock.getRequestedFor(urlPathEqualTo("/tv/1397")));
    }

    @Test
    void corsPreflightShouldAllowPatchFromAnyOrigin() throws Exception {
        mockMvc.perform(options(TV_SHOWS_API_URL + "/{id}", tvShowId)
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "PATCH"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
    }

    @Test
    void setWatchedCountTest() throws Exception {
        Long secondSeasonId = tvShowJpaRepository.findById(tvShowId).orElseThrow().getSeasons().stream()
                .filter(season -> season.getSeasonNumber() == 2)
                .findFirst()
                .orElseThrow()
                .getId();

        mockMvc.perform(patch(TV_SHOWS_API_URL + "/season/{seasonId}/watched", secondSeasonId)
                        .param("count", "13"))
                .andExpect(status().isOk());

        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}", tvShowId))
                .andExpect(jsonPath("$.totalWatchedEpisodes").value(20))
                .andExpect(jsonPath("$.nextEpisode").doesNotExist());
    }

    @Test
    void seasonEndpoints_invalidValuesShouldReturnBadRequest() throws Exception {
        Long seasonId = tvShowJpaRepository.findById(tvShowId).orElseThrow().getSeasons().iterator().next().getId();

        mockMvc.perform(patch(TV_SHOWS_API_URL + "/season/{seasonId}/rate", seasonId).param("rating", "11"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch(TV_SHOWS_API_URL + "/season/{seasonId}/watched", seasonId).param("count", "-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch(TV_SHOWS_API_URL + "/season/{seasonId}/watched", seasonId).param("count", "50"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(startsWith("Watched count must be between 0 and")));
        mockMvc.perform(get(TV_SHOWS_API_URL).param("size", "1000"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void saveTVShowTest_shouldFetchDetailsAndVodProvidersInSingleRequest() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1399"))
                .withQueryParam("append_to_response", WireMock.equalTo("watch/providers,translations"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_tv_show_sync_response.json")));

        mockMvc.perform(post(TV_SHOWS_API_URL + "/{tmdbId}", 1399L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Game of Thrones"))
                .andExpect(jsonPath("$.vodProviders[0].id").value(1899))
                .andExpect(jsonPath("$.vodProviders[0].name").value("HBO Max"));

        wireMockServer.verify(1, WireMock.getRequestedFor(urlPathMatching("/tv/1399.*")));
    }

    @Test
    void saveTVShowTest_shouldUseOriginalNameOfPolishShowWithoutPolishTranslation() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/305245"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id": 305245, "name": "Silent Night", "original_name": "Wśród nocnej ciszy",
                                 "original_language": "pl", "seasons": [],
                                 "translations": {"translations": [
                                   {"iso_639_1": "pl", "iso_3166_1": "PL", "data": {"name": ""}},
                                   {"iso_639_1": "en", "iso_3166_1": "US", "data": {"name": "Silent Night"}}]}}
                                """)));

        mockMvc.perform(post(TV_SHOWS_API_URL + "/{tmdbId}", 305245L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Wśród nocnej ciszy"))
                .andExpect(jsonPath("$.originalName").value("Wśród nocnej ciszy"));
    }

    @Test
    void saveTVShowTest_shouldUsePolishNameWithEnglishFallbackAndKeepOriginalName() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/93405"))
                .withQueryParam("language", WireMock.equalTo("en-US"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id": 93405, "name": "Squid Game", "original_name": "오징어 게임", "seasons": [],
                                 "translations": {"translations": [
                                   {"iso_639_1": "pl", "iso_3166_1": "PL", "data": {"name": "Gra w kałamarnicę"}}]}}
                                """)));
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/64320"))
                .withQueryParam("language", WireMock.equalTo("en-US"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id": 64320, "name": "Oh My Venus", "original_name": "오 마이 비너스", "seasons": [],
                                 "translations": {"translations": [
                                   {"iso_639_1": "pl", "iso_3166_1": "PL", "data": {"name": ""}}]}}
                                """)));

        mockMvc.perform(post(TV_SHOWS_API_URL + "/{tmdbId}", 93405L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Gra w kałamarnicę"))
                .andExpect(jsonPath("$.originalName").value("오징어 게임"));
        mockMvc.perform(post(TV_SHOWS_API_URL + "/{tmdbId}", 64320L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Oh My Venus"))
                .andExpect(jsonPath("$.originalName").value("오 마이 비너스"));

        mockMvc.perform(get(TV_SHOWS_API_URL).param("search", "오징어"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Gra w kałamarnicę")));
    }

    @Test
    void getSeasonEpisodesTest_shouldReturnPolishEpisodesWithEnglishFallbackAndCacheThem() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1396/season/2"))
                .withQueryParam("language", WireMock.equalTo("pl-PL"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"season_number": 2, "episodes": [
                                  {"episode_number": 1, "name": "Pierwszy", "overview": "Sezon się zaczyna.",
                                   "air_date": "2009-03-08", "runtime": 47, "still_path": "/first.jpg",
                                   "vote_average": 8.2, "episode_type": "standard"},
                                  {"episode_number": 13, "name": "Odcinek 13", "overview": "", "air_date": null,
                                   "runtime": null, "still_path": null, "vote_average": 0.0, "episode_type": "finale"}]}
                                """)));
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1396/season/2"))
                .withQueryParam("language", WireMock.equalTo("en-US"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"season_number": 2, "episodes": [
                                  {"episode_number": 1, "name": "First", "overview": "The season opens.",
                                   "air_date": "2009-03-08", "runtime": 47, "still_path": "/first.jpg",
                                   "vote_average": 8.2, "episode_type": "standard"},
                                  {"episode_number": 13, "name": "Last", "overview": "", "air_date": null,
                                   "runtime": null, "still_path": null, "vote_average": 0.0, "episode_type": "finale"}]}
                                """)));

        for (int call = 0; call < 2; call++) {
            mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}/seasons/{seasonNumber}/episodes", tvShowId, 2))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].episodeNumber").value(1))
                    .andExpect(jsonPath("$[0].name").value("Pierwszy"))
                    .andExpect(jsonPath("$[0].overview").value("Sezon się zaczyna."))
                    .andExpect(jsonPath("$[0].airDate").value("2009-03-08"))
                    .andExpect(jsonPath("$[0].runtime").value(47))
                    .andExpect(jsonPath("$[0].stillPath").value("/first.jpg"))
                    .andExpect(jsonPath("$[0].voteAverage").value(8.2))
                    .andExpect(jsonPath("$[1].episodeNumber").value(13))
                    .andExpect(jsonPath("$[1].name").value("Last"))
                    .andExpect(jsonPath("$[1].airDate").isEmpty())
                    .andExpect(jsonPath("$[1].runtime").isEmpty())
                    .andExpect(jsonPath("$[1].stillPath").isEmpty())
                    .andExpect(jsonPath("$[1].episodeType").value("finale"));
        }

        wireMockServer.verify(1, WireMock.getRequestedFor(urlPathEqualTo("/tv/1396/season/2"))
                .withQueryParam("language", WireMock.equalTo("pl-PL")));
        wireMockServer.verify(1, WireMock.getRequestedFor(urlPathEqualTo("/tv/1396/season/2"))
                .withQueryParam("language", WireMock.equalTo("en-US")));

        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}/seasons/{seasonNumber}/episodes", tvShowId, 2)
                        .param("language", "ORIGINAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("First"))
                .andExpect(jsonPath("$[0].overview").value("The season opens."));

        wireMockServer.verify(1, WireMock.getRequestedFor(urlPathEqualTo("/tv/1396/season/2"))
                .withQueryParam("language", WireMock.equalTo("pl-PL")));
    }

    @Test
    void getTVShowDetailsTest_shouldReturnPolishOverviewWithEnglishFallbackTrailerAndBackdropsAndCacheThem() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1396"))
                .withQueryParam("append_to_response", WireMock.equalTo("translations,videos,images"))
                .withQueryParam("include_image_language", WireMock.equalTo("null,en"))
                .withQueryParam("include_video_language", WireMock.equalTo("en,pl"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id": 1396, "name": "Breaking Bad", "overview": "A chemistry teacher.",
                                 "translations": {"translations": [
                                   {"iso_639_1": "pl", "iso_3166_1": "PL", "data": {"overview": "Nauczyciel chemii."}},
                                   {"iso_639_1": "en", "iso_3166_1": "US", "data": {"overview": "A chemistry teacher."}}]},
                                 "videos": {"results": [
                                   {"key": "teaser", "iso_639_1": "en", "site": "YouTube", "type": "Teaser",
                                    "official": true, "published_at": "2013-07-01T00:00:00.000Z"},
                                   {"key": "trailer", "iso_639_1": "en", "site": "YouTube", "type": "Trailer",
                                    "official": true, "published_at": "2008-01-01T00:00:00.000Z"}]},
                                 "images": {"backdrops": [
                                   {"file_path": "/titled.jpg", "iso_639_1": "en", "vote_average": 9.0},
                                   {"file_path": "/textless.jpg", "iso_639_1": null, "vote_average": 5.0}]}}
                                """)));
        Long untranslatedId = saveShow(1399L, "Game of Thrones", TrackingType.WATCHING, 1899L);
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1399"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id": 1399, "name": "Game of Thrones",
                                 "translations": {"translations": [
                                   {"iso_639_1": "pl", "iso_3166_1": "PL", "data": {"overview": ""}},
                                   {"iso_639_1": "en", "iso_3166_1": "US", "data": {"overview": "Seven kingdoms."}}]}}
                                """)));

        for (int call = 0; call < 2; call++) {
            mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}/details", tvShowId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.overview").value("Nauczyciel chemii."))
                    .andExpect(jsonPath("$.trailerKey").value("trailer"))
                    .andExpect(jsonPath("$.backdrops", contains("/textless.jpg", "/titled.jpg")));
        }
        wireMockServer.verify(1, WireMock.getRequestedFor(urlPathEqualTo("/tv/1396")));

        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}/details", tvShowId).param("language", "ORIGINAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overview").value("A chemistry teacher."));
        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}/details", untranslatedId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overview").value("Seven kingdoms."));
    }

    @Test
    void getTVShowDetailsTest_shouldReturnNoOverviewTrailerOrBackdropsWhenTmdbHasNone() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1396"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id": 1396, "name": "Breaking Bad", "translations": {"translations": []}}
                                """)));

        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}/details", tvShowId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overview").isEmpty())
                .andExpect(jsonPath("$.trailerKey").isEmpty())
                .andExpect(jsonPath("$.backdrops").isEmpty());
    }

    @Test
    void getTVShowDetailsTest_shouldFallBackToPolishTrailerWithoutEnglishOne() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1396"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id": 1396, "name": "Silent Night", "translations": {"translations": []},
                                 "videos": {"results": [
                                   {"key": "zapowiedz", "iso_639_1": "pl", "site": "YouTube", "type": "Teaser",
                                    "official": true, "published_at": "2026-10-13T00:00:00.000Z"}]}}
                                """)));

        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}/details", tvShowId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trailerKey").value("zapowiedz"));
    }

    @Test
    void getTVShowDetailsTest_shouldReturnNotFoundForUnknownTVShow() throws Exception {
        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}/details", Long.MAX_VALUE))
                .andExpect(status().isNotFound());

        wireMockServer.verify(0, WireMock.getRequestedFor(urlPathMatching("/tv/.*")));
    }

    @Test
    void getSeasonEpisodesTest_shouldReturnNotFoundForUnknownTVShow() throws Exception {
        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}/seasons/{seasonNumber}/episodes", Long.MAX_VALUE, 1))
                .andExpect(status().isNotFound());

        wireMockServer.verify(0, WireMock.getRequestedFor(urlPathMatching("/tv/.*")));
    }

    @Test
    void getSeasonEpisodesTest_shouldReturnNotFoundWhenTmdbHasNoSuchSeason() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1396/season/9"))
                .willReturn(aResponse().withStatus(404)));

        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}/seasons/{seasonNumber}/episodes", tvShowId, 9))
                .andExpect(status().isNotFound());
    }

    private Long saveShow(Long tmdbId, String name, TrackingType trackingType, Long providerId) {
        TVShowEntity tvShow = new TVShowEntity();
        tvShow.setTmdbId(tmdbId);
        tvShow.setName(name);
        tvShow.setTrackingType(trackingType);
        tvShow.setUpdatedAt(UPDATED_AT);
        tvShow.getVodProviders().add(vodProviderJpaRepository.findById(providerId).orElseThrow());
        return tvShowJpaRepository.save(tvShow).getId();
    }

    private void saveSortableShow(Long tmdbId, String name, String originalName, LocalDate firstAirDate,
                                  OffsetDateTime updatedAt) {
        TVShowEntity tvShow = new TVShowEntity();
        tvShow.setTmdbId(tmdbId);
        tvShow.setName(name);
        tvShow.setOriginalName(originalName);
        tvShow.setFirstAirDate(firstAirDate);
        tvShow.setTrackingType(TrackingType.WATCHING);
        tvShow.setUpdatedAt(updatedAt);
        tvShowJpaRepository.save(tvShow);
    }

    private void stubTmdbSearch(String query, String body) {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/search/tv"))
                .withQueryParam("query", WireMock.equalTo(query))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));
    }

    private Long saveAiringShow(LocalDate nextEpisodeAirDate) {
        TVShowEntity tvShow = new TVShowEntity();
        tvShow.setTmdbId(153312L);
        tvShow.setName("Tulsa King");
        tvShow.setNumberOfEpisodes(10);
        tvShow.setNumberOfSeasons(1);
        tvShow.setTrackingType(TrackingType.WATCHING);
        tvShow.setUpdatedAt(UPDATED_AT);
        tvShow.addSeason(createSeason(1, 10, 6));
        tvShow.setLastEpisodeToAir(new ScheduledEpisodeEmbeddable(1, 6, LocalDate.now().minusDays(7)));
        tvShow.setNextEpisodeToAir(new ScheduledEpisodeEmbeddable(1, 7, nextEpisodeAirDate));
        return tvShowJpaRepository.save(tvShow).getId();
    }

    private SeasonEntity createSeason(int seasonNumber, int episodeCount, int watchedCount) {
        SeasonEntity season = new SeasonEntity();
        season.setName("Season " + seasonNumber);
        season.setSeasonNumber(seasonNumber);
        season.setEpisodeCount(episodeCount);
        season.setWatchedCount(watchedCount);
        season.setAirDate(LocalDate.of(2008, 1, 20));
        return season;
    }
}
