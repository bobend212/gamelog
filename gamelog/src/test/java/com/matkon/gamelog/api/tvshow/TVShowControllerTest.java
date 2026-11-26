package com.matkon.gamelog.api.tvshow;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.matkon.gamelog.IntegrationTest;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;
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

import java.time.LocalDateTime;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.matkon.gamelog.IntegrationTestHelper.startWireMock;
import static com.matkon.gamelog.IntegrationTestHelper.stopWireMock;
import static com.matkon.gamelog.IntegrationTestHelper.wireMockServer;
import static com.matkon.gamelog.IntegrationTestHelper.wiremockProperties;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class TVShowControllerTest {

    private static final String TV_SHOWS_API_URL = "/api/tv-shows";
    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2020, 1, 1, 10, 0);

    @Autowired
    MockMvc mockMvc;

    @Autowired
    TVShowJpaRepository tvShowJpaRepository;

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
        tvShow.getVodProviders().add("/netflix.jpg;Netflix");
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
                .andExpect(jsonPath("$.content[0].vodProviders[0]").value("/netflix.jpg;Netflix"));
    }

    @Test
    void getSingleTVShowTest() throws Exception {
        mockMvc.perform(get(TV_SHOWS_API_URL + "/{id}", tvShowId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seasons.length()").value(2))
                .andExpect(jsonPath("$.percentageProgress").value(50));
    }

    @Test
    void updateTrackingTypeTest_shouldBumpUpdatedAt() throws Exception {
        mockMvc.perform(patch(TV_SHOWS_API_URL + "/{id}", tvShowId)
                        .param("trackingType", "COMPLETED"))
                .andExpect(status().isOk());

        TVShowEntity updated = tvShowJpaRepository.findById(tvShowId).orElseThrow();
        assertEquals(TrackingType.COMPLETED, updated.getTrackingType());
        assertTrue(updated.getUpdatedAt().isAfter(UPDATED_AT));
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
                .andExpect(jsonPath("$.vodProviders[0]").value("/max.jpg;Max"));

        wireMockServer.verify(1, WireMock.getRequestedFor(urlPathMatching("/tv/1399.*")));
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
