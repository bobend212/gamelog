package com.matkon.gamelog.api.tvshow;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.matkon.gamelog.IntegrationTest;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import com.matkon.gamelog.infrastructure.common.database.VodProviderJpaRepository;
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
import static com.matkon.gamelog.IntegrationTestHelper.wireMockServer;
import static com.matkon.gamelog.IntegrationTestHelper.wiremockProperties;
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
                .andExpect(jsonPath("$.content[0].nextEpisodeSeasonAirDate").value("2027-10-27"));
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
                {"page": 1, "results": [{"id": 1396, "name": "Breaking Bad"}, {"id": 95396, "name": "Severance"}]}
                """);

        mockMvc.perform(get(TV_SHOWS_API_URL + "/search").param("query", "breaking library"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tmdbId").value(1396))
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
                .withQueryParam("append_to_response", WireMock.equalTo("watch/providers"))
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

    private void saveShow(Long tmdbId, String name, TrackingType trackingType, Long providerId) {
        TVShowEntity tvShow = new TVShowEntity();
        tvShow.setTmdbId(tmdbId);
        tvShow.setName(name);
        tvShow.setTrackingType(trackingType);
        tvShow.setUpdatedAt(UPDATED_AT);
        tvShow.getVodProviders().add(vodProviderJpaRepository.findById(providerId).orElseThrow());
        tvShowJpaRepository.save(tvShow);
    }

    private void stubTmdbSearch(String query, String body) {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/search/tv"))
                .withQueryParam("query", WireMock.equalTo(query))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));
    }

    private SeasonEntity createSeason(int seasonNumber, int episodeCount, int watchedCount) {
        SeasonEntity season = new SeasonEntity();
        season.setName("Season " + seasonNumber);
        season.setSeasonNumber(seasonNumber);
        season.setEpisodeCount(episodeCount);
        season.setWatchedCount(watchedCount);
        return season;
    }
}
