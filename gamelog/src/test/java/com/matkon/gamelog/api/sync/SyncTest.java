package com.matkon.gamelog.api.sync;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.matkon.gamelog.IntegrationTest;
import com.matkon.gamelog.domain.tvshow.model.TVShow;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import com.matkon.gamelog.domain.tvshow.ports.out.TVShowPersistencePort;
import com.matkon.gamelog.infrastructure.common.database.VodProviderJpaRepository;
import com.matkon.gamelog.infrastructure.movie.database.GenreEntity;
import com.matkon.gamelog.infrastructure.movie.database.MovieEntity;
import com.matkon.gamelog.infrastructure.movie.database.MovieJpaRepository;
import com.matkon.gamelog.infrastructure.security.AuthenticatedUser;
import com.matkon.gamelog.infrastructure.tvshow.database.SeasonEntity;
import com.matkon.gamelog.infrastructure.tvshow.database.TVShowEntity;
import com.matkon.gamelog.infrastructure.tvshow.database.TVShowJpaRepository;
import com.matkon.gamelog.infrastructure.user.database.UserJpaRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.matkon.gamelog.IntegrationTestHelper.familyUser;
import static com.matkon.gamelog.IntegrationTestHelper.runAs;
import static com.matkon.gamelog.IntegrationTestHelper.startWireMock;
import static com.matkon.gamelog.IntegrationTestHelper.stopWireMock;
import static com.matkon.gamelog.IntegrationTestHelper.wireMockServer;
import static com.matkon.gamelog.IntegrationTestHelper.wiremockProperties;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class SyncTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CacheManager cacheManager;

    @Autowired
    MovieJpaRepository movieJpaRepository;

    @Autowired
    TVShowJpaRepository tvShowJpaRepository;

    @Autowired
    TVShowPersistencePort tvShowPersistencePort;

    @Autowired
    VodProviderJpaRepository vodProviderJpaRepository;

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
        movieJpaRepository.deleteAll();
        tvShowJpaRepository.deleteAll();
    }

    @Test
    void cacheManagerShouldBeCaffeine() {
        assertInstanceOf(CaffeineCacheManager.class, cacheManager);
    }

    @Test
    void syncAllMovies_shouldEvictSingleMovieCache() throws Exception {
        MovieEntity movie = new MovieEntity();
        movie.setTmdbId(550L);
        movie.setTitle("Fight Club");
        movie.setVodProviders(new HashSet<>());
        movieJpaRepository.save(movie);
        stubMovieDetails();

        Cache cache = cacheManager.getCache("single_movie");
        cache.put(movie.getId(), "stale");

        mockMvc.perform(patch("/api/sync/movies"))
                .andExpect(status().isOk());

        assertNull(cache.get(movie.getId()));
    }

    @Test
    void syncAllMovies_shouldRefreshEveryFieldForEveryMovie() throws Exception {
        for (long tmdbId = 600; tmdbId < 603; tmdbId++) {
            MovieEntity movie = new MovieEntity();
            movie.setTmdbId(tmdbId);
            movie.setTitle("Movie " + tmdbId);
            movie.setVodProviders(new HashSet<>());
            movieJpaRepository.save(movie);
        }
        stubMovieDetails();

        mockMvc.perform(patch("/api/sync/movies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemsProcessed").value(3))
                .andExpect(jsonPath("$.itemsUpdated").value(3));

        wireMockServer.verify(3, WireMock.getRequestedFor(urlPathMatching("/movie/\\d+")));
        movieJpaRepository.findAll().forEach(movie -> {
            assertEquals(2, movie.getVodProviders().size());
            assertEquals(LocalDate.of(2025, 2, 21), movie.getReleaseDatePl());
            assertEquals(LocalDate.of(2025, 1, 21), movie.getDigitalReleaseDate());
            assertEquals(LocalDate.of(2025, 3, 14), movie.getDigitalReleaseDatePl());
            assertEquals("Shrek", movie.getTitle());
            assertEquals("Shrek", movie.getOriginalTitle());
            assertEquals("Released", movie.getStatus());
            assertEquals("/o04jZs5SXhbvhqO4981W7KJXOWZ.jpg", movie.getPoster());
            assertEquals(Set.of(16L, 35L, 14L, 12L, 10751L),
                    movie.getGenres().stream().map(GenreEntity::getId).collect(Collectors.toSet()));
        });
    }

    @Test
    void syncTVShows_shouldEvictSingleTVShowCache() throws Exception {
        Cache cache = cacheManager.getCache("single_tvShow");
        cache.put(1L, "stale");

        mockMvc.perform(patch("/api/sync/tv-shows")
                        .param("trackingType", "WATCHING"))
                .andExpect(status().isOk());

        assertNull(cache.get(1L));
    }

    @Test
    void updateSyncedData_shouldNotOverwriteConcurrentTrackingTypeNorUpdatedAt() {
        OffsetDateTime updatedAt = OffsetDateTime.of(2020, 1, 1, 10, 0, 0, 0, ZoneOffset.UTC);
        TVShowEntity entity = new TVShowEntity();
        entity.setTmdbId(1399L);
        entity.setName("Old name");
        entity.setTrackingType(TrackingType.WATCHING);
        entity.setUpdatedAt(updatedAt);
        Long id = tvShowJpaRepository.save(entity).getId();

        TVShow staleSnapshot = tvShowPersistencePort.findById(id).orElseThrow();

        TVShowEntity userEdit = tvShowJpaRepository.findById(id).orElseThrow();
        userEdit.setTrackingType(TrackingType.COMPLETED);
        tvShowJpaRepository.save(userEdit);

        staleSnapshot.setName("Game of Thrones");
        tvShowPersistencePort.updateSyncedData(staleSnapshot);

        TVShowEntity afterSync = tvShowJpaRepository.findById(id).orElseThrow();
        assertAll(
                () -> assertEquals("Game of Thrones", afterSync.getName()),
                () -> assertEquals(TrackingType.COMPLETED, afterSync.getTrackingType()),
                () -> assertTrue(updatedAt.isEqual(afterSync.getUpdatedAt()))
        );
    }

    @Test
    void syncTVShows_shouldMergeSeasonsAndKeepUserProgress() throws Exception {
        OffsetDateTime updatedAt = OffsetDateTime.of(2020, 1, 1, 10, 0, 0, 0, ZoneOffset.UTC);
        TVShowEntity tvShow = new TVShowEntity();
        tvShow.setTmdbId(1396L);
        tvShow.setName("Breaking Bad");
        tvShow.setPosterPath("/ggFHVNu6YYI5L9pCfOacjizRGt.jpg");
        tvShow.setStatus("Ended");
        tvShow.setFirstAirDate(LocalDate.of(2008, 1, 20));
        tvShow.setLastAirDate(LocalDate.of(2013, 9, 29));
        tvShow.setNumberOfEpisodes(7);
        tvShow.setNumberOfSeasons(1);
        tvShow.setTrackingType(TrackingType.WATCHING);
        tvShow.setUpdatedAt(updatedAt);
        tvShow.getVodProviders().add(vodProviderJpaRepository.findById(8L).orElseThrow());
        SeasonEntity firstSeason = new SeasonEntity();
        firstSeason.setName("Season 1");
        firstSeason.setSeasonNumber(1);
        firstSeason.setAirDate(LocalDate.of(2008, 1, 20));
        firstSeason.setEpisodeCount(6);
        firstSeason.setWatchedCount(5);
        firstSeason.setRating(4.0);
        tvShow.addSeason(firstSeason);
        Long id = tvShowJpaRepository.save(tvShow).getId();

        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1396"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_tv_show_with_seasons_response.json")));

        mockMvc.perform(patch("/api/sync/tv-shows").param("trackingType", "WATCHING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemsUpdated").value(1))
                .andExpect(jsonPath("$.fieldChanges.length()").value(4))
                .andExpect(jsonPath("$.fieldChanges[?(@.title == 'Breaking Bad - Season: 1')].fieldName").value("No. of episodes"))
                .andExpect(jsonPath("$.fieldChanges[?(@.fieldName == 'Season 2')].title").value("Breaking Bad - New Season"));

        TVShowEntity afterSync = tvShowJpaRepository.findById(id).orElseThrow();
        Map<Integer, SeasonEntity> seasons = afterSync.getSeasons().stream()
                .collect(Collectors.toMap(SeasonEntity::getSeasonNumber, Function.identity()));
        assertAll(
                () -> assertEquals(20, afterSync.getNumberOfEpisodes()),
                () -> assertTrue(updatedAt.isEqual(afterSync.getUpdatedAt())),
                () -> assertEquals(Set.of(1, 2), seasons.keySet()),
                () -> assertEquals(7, seasons.get(1).getEpisodeCount()),
                () -> assertEquals(5, seasons.get(1).getWatchedCount()),
                () -> assertEquals(4.0, seasons.get(1).getRating()),
                () -> assertEquals(13, seasons.get(2).getEpisodeCount())
        );
    }

    @Test
    void syncTVShows_shouldSyncEveryUsersShowsAndGiveNewSeasonsToTheirOwner() throws Exception {
        UserDetails family = familyUser(userJpaRepository, userDetailsService);
        AtomicReference<Long> id = new AtomicReference<>();
        runAs(family, () -> {
            TVShowEntity tvShow = new TVShowEntity();
            tvShow.setTmdbId(1396L);
            tvShow.setName("Breaking Bad");
            tvShow.setNumberOfEpisodes(6);
            tvShow.setNumberOfSeasons(1);
            tvShow.setTrackingType(TrackingType.WATCHING);
            SeasonEntity firstSeason = new SeasonEntity();
            firstSeason.setName("Season 1");
            firstSeason.setSeasonNumber(1);
            firstSeason.setAirDate(LocalDate.of(2008, 1, 20));
            firstSeason.setEpisodeCount(6);
            firstSeason.setWatchedCount(5);
            tvShow.addSeason(firstSeason);
            id.set(tvShowJpaRepository.save(tvShow).getId());
        });
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1396"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_tv_show_with_seasons_response.json")));

        try {
            mockMvc.perform(patch("/api/sync/tv-shows/all"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.itemsProcessed").value(1))
                    .andExpect(jsonPath("$.itemsUpdated").value(1));

            runAs(family, () -> {
                Map<Integer, SeasonEntity> seasons = tvShowJpaRepository.findById(id.get()).orElseThrow().getSeasons().stream()
                        .collect(Collectors.toMap(SeasonEntity::getSeasonNumber, Function.identity()));
                assertAll(
                        () -> assertEquals(Set.of(1, 2), seasons.keySet()),
                        () -> assertEquals(5, seasons.get(1).getWatchedCount()),
                        () -> assertEquals(((AuthenticatedUser) family).getId(), seasons.get(2).getUserId())
                );
            });
        } finally {
            runAs(family, tvShowJpaRepository::deleteAll);
        }
    }

    private void stubMovieDetails() {
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .withQueryParam("append_to_response", equalTo("watch/providers,release_dates,translations"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_get_movie_save_response.json")));
    }
}
